package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Component
public class ShortLinkRule implements Rule {

    private static final Set<String> HOSTS = Set.of(
            "bit.ly", "tinyurl.com", "rb.gy", "cutt.ly", "t.co", "shorturl.at",
            "forms.gle", "is.gd", "ow.ly"
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        List<String> urls = data.urls();
        if (urls == null || urls.isEmpty()) {
            return Optional.empty();
        }
        for (String url : urls) {
            String host = TextUtil.extractHost(url);
            if (host != null && (HOSTS.contains(host)
                    || url.toLowerCase(Locale.ROOT).contains("docs.google.com/forms"))) {
                return Optional.of(new RuleFlag(
                        "R007",
                        "Shortened URL or external form link detected",
                        Severity.MEDIUM,
                        url,
                        "The offer contains a shortened URL or third-party form link (" + host + ") instead of an official corporate portal.",
                        "DOCUMENT_URLS"
                ));
            }
        }
        return Optional.empty();
    }
}
