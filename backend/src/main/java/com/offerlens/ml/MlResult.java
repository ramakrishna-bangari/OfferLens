package com.offerlens.ml;

public record MlResult(
        String label,
        double fraudProb,
        int matchedTokens,
        boolean sufficientEvidence,
        String version
) {
}
