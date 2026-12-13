package com.offerlens.domain;

public record DomainInfo(
        String domain,
        String dnsStatus,
        String tlsStatus,
        String emailMatch,
        boolean freeEmail,
        String notes
) {
}
