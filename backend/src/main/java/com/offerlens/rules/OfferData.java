package com.offerlens.rules;

import java.util.List;

public record OfferData(
        String text,
        String company,
        String website,
        String email,
        List<String> emails,
        List<String> urls,
        List<String> amounts
) {
}
