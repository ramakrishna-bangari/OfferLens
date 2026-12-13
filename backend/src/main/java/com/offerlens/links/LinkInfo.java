package com.offerlens.links;

public record LinkInfo(
        String url,
        String host,
        String status,
        String reason
) {
}
