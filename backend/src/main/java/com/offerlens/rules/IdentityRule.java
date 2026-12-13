package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class IdentityRule implements Rule {

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        boolean hasWebsite = data.website() != null && !data.website().isBlank();
        String email = data.email();
        if ((email == null || email.isBlank()) && data.emails() != null && !data.emails().isEmpty()) {
            email = data.emails().get(0);
        }
        String domain = TextUtil.emailDomain(email);
        boolean hasCorpEmail = domain != null && !EmailRule.FREE_DOMAINS.contains(domain);

        boolean hasCorpUrl = data.urls() != null && data.urls().stream()
                .map(TextUtil::extractHost)
                .anyMatch(h -> h != null && !h.contains("forms.gle") && !h.contains("bit.ly")
                        && !h.contains("whatsapp") && !h.contains("t.me"));

        if (!hasWebsite && !hasCorpEmail && !hasCorpUrl) {
            String name = data.company() != null && !data.company().isBlank() ? data.company() : "Unspecified";
            return Optional.of(new RuleFlag(
                    "R010",
                    "No verifiable corporate website or corporate email domain",
                    Severity.MEDIUM,
                    "Company: " + name,
                    "No official corporate website or corporate email domain was found to independently verify the employer's identity.",
                    "IDENTITY_CHECK"
            ));
        }
        return Optional.empty();
    }
}
