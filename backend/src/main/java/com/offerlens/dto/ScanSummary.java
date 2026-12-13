package com.offerlens.dto;

import java.time.Instant;

public record ScanSummary(
        String scanId,
        String filename,
        String company,
        String status,
        int score,
        String verdict,
        String mlLabel,
        double fraudProb,
        String modelVersion,
        Instant createdAt
) {
}
