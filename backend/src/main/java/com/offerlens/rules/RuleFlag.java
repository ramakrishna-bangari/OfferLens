package com.offerlens.rules;

public record RuleFlag(
        String id,
        String title,
        Severity severity,
        String evidence,
        String reason,
        String source
) {
}
