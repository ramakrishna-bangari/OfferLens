package com.offerlens.controller;

import com.offerlens.dto.ScanResult;
import com.offerlens.dto.ScanSummary;
import com.offerlens.report.ScanService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/scans")
public class ScanController {

    private final ScanService scanService;

    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ScanResult> scanPdf(
            @RequestHeader(value = "X-Session-Token", required = false) String sessionToken,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "offerText", required = false) String offerText,
            @RequestParam(value = "companyName", required = false) String companyName,
            @RequestParam(value = "companyWebsite", required = false) String companyWebsite,
            @RequestParam(value = "senderEmail", required = false) String senderEmail

    ) throws IOException {
        if ((file == null || file.isEmpty()) && (offerText == null || offerText.isBlank())) {
            throw new IllegalArgumentException("Please upload a PDF or provide offer text.");
        }
        return ResponseEntity.ok(scanService.analyzeOffer(sessionToken, file, offerText, companyName, companyWebsite, senderEmail));
    }

    @PostMapping(value = "/text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ScanResult> scanText(
            @RequestHeader(value = "X-Session-Token", required = false) String sessionToken,
            @RequestBody(required = false) TextRequest req

    ) throws IOException {

        if (req == null || req.offerText() == null || req.offerText().isBlank()) {
            throw new IllegalArgumentException("Offer text cannot be empty.");
        }
        return ResponseEntity.ok(scanService.analyzeOffer(sessionToken, null, req.offerText(), req.companyName(), req.companyWebsite(), req.senderEmail()));
    }

    @GetMapping
    public ResponseEntity<List<ScanSummary>> listScans(
            @RequestHeader(value = "X-Session-Token", required = false) String sessionToken
    ) {
        return ResponseEntity.ok(scanService.listScans(sessionToken));
    }
    @GetMapping("/{id}")
    public ResponseEntity<ScanResult> getScan(
            @PathVariable String id,
            @RequestHeader(value = "X-Session-Token", required = false) String sessionToken

    ) {
        return scanService.getScan(id, sessionToken).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteScan(
            @PathVariable String id,
            @RequestHeader(value = "X-Session-Token", required = false) String sessionToken

    ) {
        return scanService.deleteScan(id, sessionToken) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
    public record TextRequest(String offerText, String companyName, String companyWebsite, String senderEmail) {
    }
}
