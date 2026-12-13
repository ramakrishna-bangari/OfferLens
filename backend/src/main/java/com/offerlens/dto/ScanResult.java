package com.offerlens.dto;

import com.offerlens.domain.DomainInfo;
import com.offerlens.links.LinkInfo;
import com.offerlens.ml.MlResult;
import com.offerlens.rules.RuleFlag;
import com.offerlens.scoring.ScoreBreakdown;

import java.time.Instant;
import java.util.List;

public record ScanResult(
        String scanId,
        String filename,
        String company,
        String website,
        String email,
        String status,
        int score,
        String verdict,
        String text,
        List<String> emails,
        List<String> urls,
        List<String> amounts,
        MlResult ml,
        List<RuleFlag> flags,
        DomainInfo domain,
        List<LinkInfo> links,
        ScoreBreakdown breakdown,
        Instant createdAt
) {
}
