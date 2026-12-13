package com.offerlens.report;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.offerlens.document.DocData;
import com.offerlens.document.PdfReader;
import com.offerlens.domain.DomainCheck;
import com.offerlens.domain.DomainInfo;
import com.offerlens.dto.ScanResult;
import com.offerlens.dto.ScanSummary;
import com.offerlens.entity.Scan;
import com.offerlens.links.LinkCheck;
import com.offerlens.links.LinkInfo;
import com.offerlens.ml.MlModel;
import com.offerlens.ml.MlResult;
import com.offerlens.repository.ScanRepo;
import com.offerlens.rules.OfferData;
import com.offerlens.rules.RuleEngine;
import com.offerlens.rules.RuleFlag;
import com.offerlens.scoring.RiskScorer;
import com.offerlens.scoring.ScoreBreakdown;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ScanService {

    private final PdfReader pdfReader;
    private final MlModel mlModel;
    private final RuleEngine ruleEngine;
    private final DomainCheck domainCheck;
    private final LinkCheck linkCheck;
    private final RiskScorer riskScorer;
    private final ScanRepo scanRepo;
    private final ObjectMapper mapper;

    public ScanService(PdfReader pdfReader, MlModel mlModel, RuleEngine ruleEngine, DomainCheck domainCheck, LinkCheck linkCheck, RiskScorer riskScorer, ScanRepo scanRepo, ObjectMapper mapper) {
        this.pdfReader = pdfReader;
        this.mlModel = mlModel;
        this.ruleEngine = ruleEngine;
        this.domainCheck = domainCheck;
        this.linkCheck = linkCheck;
        this.riskScorer = riskScorer;
        this.scanRepo = scanRepo;
        this.mapper = mapper;
    }

    public ScanResult analyzeOffer(String sessionToken, MultipartFile file, String rawText, String company, String website, String email) throws IOException {
        if (sessionToken == null || sessionToken.isBlank()) {
            throw new IllegalArgumentException("Missing session token.");
        }

        DocData doc;
        String filename;

        if (file != null && !file.isEmpty()) {
            doc = pdfReader.parsePdf(file);
            filename = sanitizeFilename(file.getOriginalFilename());
        } else if (rawText != null && !rawText.isBlank()) {
            doc = pdfReader.parseText(rawText);
            filename = (company != null && !company.isBlank()) ? sanitizeFilename(company.trim().replaceAll("\\s+", "_") + "_offer.txt") : "pasted_offer.txt";
        } else {
            throw new IllegalArgumentException("Please upload a PDF file or paste the offer letter text.");
        }

        String sender = (email != null && !email.isBlank()) ? email.trim() : (!doc.emails().isEmpty() ? doc.emails().get(0) : null);

        String inferredWebsite = (website != null && !website.isBlank()) ? website.trim() : extractCompanyUrl(doc.urls());

        String inferredCompany = (company != null && !company.isBlank()) ? company.trim() : inferCompanyName(inferredWebsite, sender);

        OfferData data = new OfferData(doc.text(), inferredCompany, inferredWebsite, sender, doc.emails(), doc.urls(), doc.amounts());

        MlResult ml = mlModel.predict(doc.text());
        List<RuleFlag> flags = ruleEngine.evaluate(data);
        DomainInfo domain = domainCheck.checkDomain(inferredWebsite, sender);
        List<LinkInfo> links = linkCheck.checkLinks(doc.urls(), inferredWebsite);
        ScoreBreakdown breakdown = riskScorer.calcScore(flags, ml, domain, links);

        String id = "OL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant now = Instant.now();

        ScanResult result = new ScanResult(id, filename, inferredCompany, inferredWebsite != null ? inferredWebsite : "", sender != null ? sender : "", "COMPLETED", breakdown.totalScore(), breakdown.verdict(), doc.text(), doc.emails(), doc.urls(), doc.amounts(), ml, flags, domain, links, breakdown, now);

        Scan entity = new Scan();
        entity.setId(id);
        entity.setSessionToken(cap(sessionToken.trim(), 64));
        entity.setFilename(cap(filename, 255));
        entity.setCompany(cap(result.company(), 255));
        entity.setWebsite(cap(result.website(), 255));
        entity.setEmail(cap(result.email(), 255));
        entity.setStatus("COMPLETED");
        entity.setScore(result.score());
        entity.setVerdict(result.verdict());
        entity.setModelVersion(ml.version());
        entity.setMlLabel(ml.label());
        entity.setFraudProb(ml.fraudProb());
        entity.setExtractedText(doc.text());
        entity.setReportJson(toJson(result));
        entity.setCreatedAt(now);

        scanRepo.save(entity);
        return result;
    }

    @Transactional(readOnly = true)
    public List<ScanSummary> listScans(String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            return List.of();
        }
        return scanRepo.findSummariesBySessionToken(sessionToken.trim());
    }

    @Transactional(readOnly = true)
    public Optional<ScanResult> getScan(String id, String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            return Optional.empty();
        }
        return scanRepo.findByIdAndSessionToken(id, sessionToken.trim()).map(this::fromJson);
    }

    @Transactional
    public boolean deleteScan(String id, String sessionToken) {
        if (id == null || id.isBlank()) return false;

        Optional<Scan> found = scanRepo.findById(id.trim());

        if (found.isEmpty()) return false;

        if (sessionToken == null || !found.get().getSessionToken().equals(sessionToken.trim())) {
            return false;
        }

        scanRepo.delete(found.get());
        return true;
    }

    private String extractCompanyUrl(List<String> urls) {
        if (urls == null) return null;
        for (String url : urls) {
            String lower = url.toLowerCase();
            if (!lower.contains("bit.ly") && !lower.contains("tinyurl.com") && !lower.contains("forms.gle") && !lower.contains("docs.google.com/forms") && !lower.contains("wa.me") && !lower.contains("whatsapp.com") && !lower.contains("t.me")) {
                return url;
            }
        }
        return null;
    }

    private String inferCompanyName(String website, String email) {
        String source = website;
        if ((source == null || source.isBlank()) && email != null && email.contains("@")) {
            String domain = email.substring(email.indexOf('@') + 1).toLowerCase();
            if (!com.offerlens.rules.EmailRule.FREE_DOMAINS.contains(domain)) {
                source = domain;
            }
        }
        if (source == null || source.isBlank()) {
            return "Offer Document";
        }
        String host = com.offerlens.rules.TextUtil.extractHost(source);
        if (host == null) return "Offer Document";
        String base = host.split("\\.")[0];
        return base.isEmpty() ? "Offer Document" : Character.toUpperCase(base.charAt(0)) + base.substring(1);
    }

    private String cap(String value, int maxLen) {
        if (value == null) return null;
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) {
            return "offer.pdf";
        }
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String toJson(ScanResult result) {
        try {
            return mapper.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize scan result", e);
        }
    }

    private ScanResult fromJson(Scan entity) {
        try {
            return mapper.readValue(entity.getReportJson(), ScanResult.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize scan result", e);
        }
    }
}
