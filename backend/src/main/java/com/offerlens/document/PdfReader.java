package com.offerlens.document;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.action.PDAction;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfReader {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PdfReader.class);

    private static final long MAX_BYTES = 5L * 1024L * 1024L;
    private static final int MAX_PAGES = 20;
    private static final int MAX_OCR_PAGES = 3;
    private static final int MAX_TEXT_CHARS = 50_000;
    private static final int MAX_PROCESS_OUTPUT = 1_000_000;

    private static final Pattern EMAIL_RE = Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

    private static final Pattern URL_RE = Pattern.compile("(?:https?://|www\\.)[^\\s<>\"')\\]]+", Pattern.CASE_INSENSITIVE);

    private static final Pattern MONEY_RE = Pattern.compile("(?:₹|INR|Rs\\.?|\\$|USD)\\s?[0-9][0-9,]*(?:\\.[0-9]{1,2})?", Pattern.CASE_INSENSITIVE);

    public DocData parsePdf(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded PDF file is empty.");
        }

        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("PDF file exceeds the 5 MB limit.");
        }

        String type = file.getContentType();
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";

        if ((type == null || !type.toLowerCase(Locale.ROOT).contains("pdf")) && !name.endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are supported.");
        }

        byte[] bytes = file.getBytes();

        if (bytes.length < 5 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
            throw new IllegalArgumentException("Invalid PDF header.");
        }

        try (PDDocument doc = Loader.loadPDF(bytes)) {

            int pages = doc.getNumberOfPages();

            if (pages == 0) {
                throw new IllegalArgumentException("PDF contains no pages.");
            }

            int pagesToRead = Math.min(pages, MAX_PAGES);

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setEndPage(pagesToRead);

            String rawText = stripper.getText(doc);

            StringBuilder combined = new StringBuilder(rawText != null ? rawText.trim() : "");

            List<String> annotations = extractLinkAnnotations(doc, pagesToRead);

            if (!annotations.isEmpty()) {
                combined.append("\n").append(String.join("\n", annotations));
            }

            if (combined.toString().trim().length() < 250) {

                String ocrText = runOcrFallback(doc, Math.min(pages, MAX_OCR_PAGES));

                if (!ocrText.isBlank()) {
                    combined.append("\n").append(ocrText);
                }
            }

            String bounded = combined.toString().trim();

            if (bounded.isBlank()) {
                throw new IllegalArgumentException("Could not extract readable text from PDF.");
            }

            if (bounded.length() > MAX_TEXT_CHARS) {
                bounded = bounded.substring(0, MAX_TEXT_CHARS);
            }

            return parse(bounded, pages, "PDF");
        }
    }

    public DocData parseText(String raw) {

        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Offer text cannot be empty.");
        }

        String trimmed = raw.trim();

        if (trimmed.length() > MAX_TEXT_CHARS) {
            throw new IllegalArgumentException("Offer text exceeds the 50,000 character limit.");
        }

        return parse(trimmed, 1, "TEXT");
    }

    private List<String> extractLinkAnnotations(PDDocument doc, int maxPages) {

        Set<String> uris = new LinkedHashSet<>();

        for (int i = 0; i < maxPages; i++) {

            try {
                PDPage page = doc.getPage(i);

                for (PDAnnotation ann : page.getAnnotations()) {

                    if (ann instanceof PDAnnotationLink link) {

                        PDAction action = link.getAction();

                        if (action instanceof PDActionURI uriAction && uriAction.getURI() != null) {

                            String uri = uriAction.getURI().trim();

                            if (uri.toLowerCase(Locale.ROOT).startsWith("mailto:")) {

                                uris.add(uri.substring(7));

                            } else {
                                uris.add(uri);
                            }
                        }
                    }
                }

            } catch (Exception e) {
                log.warn("Could not extract PDF links from page {}", i + 1, e);
            }
        }

        return new ArrayList<>(uris);
    }

    private String runOcrFallback(PDDocument doc, int maxPages) {

        StringBuilder sb = new StringBuilder();
        PDFRenderer renderer = new PDFRenderer(doc);

        for (int i = 0; i < maxPages; i++) {

            Path tempPng = null;

            try {
                BufferedImage img = renderer.renderImageWithDPI(i, 150);

                tempPng = Files.createTempFile("offerlens-ocr-", ".png");

                ImageIO.write(img, "png", tempPng.toFile());

                String pageText = ocrImageFile(tempPng);

                if (!pageText.isBlank()) {
                    sb.append(pageText).append("\n");
                }

                img.flush();

            } catch (Exception e) {
                log.warn("OCR failed for PDF page {}", i + 1, e);

            } finally {

                if (tempPng != null) {
                    try {
                        Files.deleteIfExists(tempPng);
                    } catch (IOException e) {
                        log.warn("Could not delete temporary OCR image", e);
                    }
                }
            }
        }

        return sb.toString().trim();
    }

    private String ocrImageFile(Path pngPath) {

        String tess = runProcess(List.of("tesseract", pngPath.toAbsolutePath().toString(), "stdout", "--psm", "6"));

        if (!tess.isBlank()) {
            return tess;
        }

        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

        if (os.contains("win")) {

            String imagePath = pngPath.toAbsolutePath().toString().replace("'", "''");

            String psScript = String.join("; ", "Add-Type -AssemblyName System.Runtime.WindowsRuntime", "$null = [Windows.Storage.StorageFile, Windows.Storage, ContentType=WindowsRuntime]", "$null = [Windows.Graphics.Imaging.BitmapDecoder, Windows.Graphics.Imaging, ContentType=WindowsRuntime]", "$null = [Windows.Media.Ocr.OcrEngine, Windows.Foundation, ContentType=WindowsRuntime]", "function Await($op, $type) { $m = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.IsGenericMethodDefinition } | Select-Object -First 1; $t = $m.MakeGenericMethod($type).Invoke($null, @($op)); $t.GetAwaiter().GetResult() }", "$file = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync('" + imagePath + "')) ([Windows.Storage.StorageFile])", "$stream = Await ($file.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream])", "$decoder = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($stream)) ([Windows.Graphics.Imaging.BitmapDecoder])", "$bitmap = Await ($decoder.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])", "$engine = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages()", "if ($null -eq $engine) { throw 'Windows OCR language is unavailable' }", "$res = Await ($engine.RecognizeAsync($bitmap)) ([Windows.Media.Ocr.OcrResult])", "Write-Output $res.Text");

            return runProcess(List.of("powershell", "-NoProfile", "-NonInteractive", "-Command", psScript));
        }

        return "";
    }

    private String runProcess(List<String> cmd) {

        Process process = null;

        try {
            process = new ProcessBuilder(cmd).redirectErrorStream(true).start();

            Process running = process;

            ByteArrayOutputStream output = new ByteArrayOutputStream();

            Thread reader = new Thread(() -> {
                try (InputStream stream = running.getInputStream()) {

                    byte[] buffer = new byte[8192];
                    int read;
                    int total = 0;

                    while ((read = stream.read(buffer)) != -1) {

                        int remaining = MAX_PROCESS_OUTPUT - total;

                        if (remaining <= 0) {
                            running.destroyForcibly();
                            break;
                        }

                        int accepted = Math.min(read, remaining);
                        output.write(buffer, 0, accepted);
                        total += accepted;
                    }

                } catch (IOException e) {
                    log.warn("Could not read external process output", e);
                }
            });

            reader.setDaemon(true);
            reader.start();

            boolean finished = process.waitFor(10, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();
                reader.join(1000);
                return "";
            }

            reader.join(2000);

            if (reader.isAlive()) {
                process.destroyForcibly();
                reader.interrupt();
                return "";
            }

            String result = output.toString(StandardCharsets.UTF_8).trim();

            return process.exitValue() == 0 ? result : "";

        } catch (Exception e) {

            log.warn("External OCR process failed", e);

            if (process != null) {
                process.destroyForcibly();
            }

            return "";
        }
    }

    private DocData parse(String text, int pages, String source) {

        return new DocData(text, matchAll(EMAIL_RE, text), matchAll(URL_RE, text), matchAll(MONEY_RE, text), pages, source);
    }

    private List<String> matchAll(Pattern pattern, String text) {

        Set<String> items = new LinkedHashSet<>();

        Matcher m = pattern.matcher(text);

        while (m.find()) {

            String val = m.group().trim();

            while (val.endsWith(".") || val.endsWith(",")) {
                val = val.substring(0, val.length() - 1);
            }

            if (!val.isEmpty()) {
                items.add(val);
            }
        }

        return new ArrayList<>(items);
    }
}
