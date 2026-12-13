package com.offerlens.scoring;

import java.util.List;

public record ScoreBreakdown(
        int ruleRisk,
        int mlRisk,
        int domainRisk,
        int linkRisk,
        int totalScore,
        String verdict,
        List<String> advice
) {
}
