package com.offerlens.scoring;

import com.offerlens.domain.DomainInfo;
import com.offerlens.links.LinkInfo;
import com.offerlens.ml.MlResult;
import com.offerlens.rules.RuleFlag;
import com.offerlens.rules.Severity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RiskScorer {

    public ScoreBreakdown calcScore(List<RuleFlag> flags, MlResult ml, DomainInfo domain, List<LinkInfo> links) {
        int rawRules = flags.stream().mapToInt(f -> f.severity().weight()).sum();
        int ruleRisk = Math.min(35, rawRules);

        int mlRisk = (ml != null && ml.sufficientEvidence()) ? Math.max(0, Math.min(25, (int) Math.round(ml.fraudProb() * 25.0))) : 0;

        int domainRisk = 0;
        if (domain != null) {
            if ("FAILED".equals(domain.dnsStatus())) domainRisk += 10;
            if ("FAILED".equals(domain.tlsStatus())) domainRisk += 8;
        }
        domainRisk = Math.min(25, domainRisk);

        int linkRisk = 0;
        if (links != null) {
            for (LinkInfo item : links) {
                if ("HIGH_RISK".equals(item.status())) linkRisk += 15;
                else if ("SUSPICIOUS".equals(item.status())) linkRisk += 8;
            }
        }
        linkRisk = Math.min(15, linkRisk);

        int total = ruleRisk + mlRisk + domainRisk + linkRisk;
        boolean hasCritical = flags.stream().anyMatch(f -> f.severity() == Severity.CRITICAL);
        if (hasCritical && total < 65) {
            total = 65;
        }
        total = Math.max(0, Math.min(100, total));

        String verdict = total >= 75 ? "VERY_HIGH_RISK" : total >= 50 ? "HIGH_RISK" : total >= 25 ? "MODERATE_RISK" : "LOW_RISK";

        return new ScoreBreakdown(ruleRisk, mlRisk, domainRisk, linkRisk, total, verdict, buildAdvice(flags, domain, links, verdict));
    }

    private List<String> buildAdvice(List<RuleFlag> flags, DomainInfo domain, List<LinkInfo> links, String verdict) {
        List<String> advice = new ArrayList<>();
        boolean hasFee = flags.stream().anyMatch(f -> f.id().equals("R001") || f.id().equals("R002") || f.id().equals("R003"));
        if (hasFee) {
            advice.add("Do NOT transfer any registration fee, security deposit, or training kit payment.");
        }
        if (domain != null && ("MISMATCH".equals(domain.emailMatch()) || domain.freeEmail())) {
            advice.add("Verify this offer directly via the company's official careers portal or corporate email.");
        }
        if (domain != null && "FAILED".equals(domain.dnsStatus())) {
            advice.add("The claimed company domain failed DNS resolution; confirm the organization's legal registration.");
        }
        if (links != null && links.stream().anyMatch(l -> "SUSPICIOUS".equals(l.status()) || "HIGH_RISK".equals(l.status()))) {
            advice.add("Avoid submitting sensitive documents or payments through shortened URLs, Google Forms, or messaging apps.");
        }
        if ("LOW_RISK".equals(verdict) && advice.isEmpty()) {
            advice.add("No major scam indicators detected. Still confirm your offer through the official recruiter or campus placement cell.");
        } else if (advice.isEmpty()) {
            advice.add("Review the flagged clauses carefully and request written clarification on official company letterhead.");
        }
        return advice;
    }
}
