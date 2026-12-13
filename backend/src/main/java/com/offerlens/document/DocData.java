package com.offerlens.document;

import java.util.List;

public record DocData(
        String text,
        List<String> emails,
        List<String> urls,
        List<String> amounts,
        int pages,
        String source
) {
}
