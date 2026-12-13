package com.offerlens.rules;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextUtil {

    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.!?\\n])\\s+");

    private static final List<String> NEGATIONS = List.of(
            "no", "not", "never", "zero", "without", "free of", "waived", "at zero cost", "company-sponsored",
            "company sponsored", "company funded", "company expense", "no candidate payment", "does not charge",
            "do not charge", "never asks", "no upfront"
    );

    private TextUtil() {
    }

    public static Optional<String> findMatch(String text, Pattern pattern, boolean skipNegated) {
        if (text == null || text.isBlank() || pattern == null) {
            return Optional.empty();
        }
        for (String sentence : SENTENCE_SPLIT.split(text)) {
            Matcher matcher = pattern.matcher(sentence);
            while (matcher.find()) {
                if (skipNegated && isNegated(sentence, matcher.start())) {
                    continue;
                }
                String trimmed = sentence.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (trimmed.length() > 220) {
                    int start = Math.max(0, matcher.start() - 60);
                    int end = Math.min(trimmed.length(), matcher.end() + 80);
                    return Optional.of(trimmed.substring(start, end).trim());
                }
                return Optional.of(trimmed);
            }
        }
        return Optional.empty();
    }

    private static boolean isNegated(String sentence, int matchStart) {
        String beforeMatch = sentence.substring(0, Math.min(matchStart, sentence.length())).toLowerCase(Locale.ROOT);
        int start = Math.max(0, beforeMatch.length() - 100);
        String context = beforeMatch.substring(start).trim();
        for (String negation : NEGATIONS) {
            Pattern negationPattern = Pattern.compile("(?:^|\\b)" + Pattern.quote(negation) + "(?:\\b|\\s)", Pattern.CASE_INSENSITIVE);
            if (negationPattern.matcher(context).find()) {
                return true;
            }
        }
        return false;
    }

    public static String emailDomain(String email) {
        if (email == null || !email.contains("@")) {
            return null;
        }
        return email.substring(email.lastIndexOf('@') + 1).trim().toLowerCase(Locale.ROOT);
    }

    public static String extractHost(String urlOrDomain) {
        if (urlOrDomain == null || urlOrDomain.isBlank()) {
            return null;
        }
        String host = urlOrDomain.trim().toLowerCase(Locale.ROOT).replaceFirst("^https?://", "");
        int slash = host.indexOf('/');
        if (slash > 0) {
            host = host.substring(0, slash);
        }
        int colon = host.indexOf(':');
        if (colon > 0) {
            host = host.substring(0, colon);
        }
        if (host.startsWith("www.")) {
            host = host.substring(4);
        }
        return host.isBlank() ? null : host;
    }

    public static String baseDomain(String host) {
        if (host == null || host.isBlank()) {
            return null;
        }
        String[] parts = host.split("\\.");
        if (parts.length <= 2) {
            return host;
        }
        String tail = parts[parts.length - 2] + "." + parts[parts.length - 1];
        if ((tail.equals("co.in") || tail.equals("co.uk") || tail.equals("org.in")
                || tail.equals("ac.in") || tail.equals("com.au")) && parts.length >= 3) {
            return parts[parts.length - 3] + "." + tail;
        }
        return tail;
    }
}
