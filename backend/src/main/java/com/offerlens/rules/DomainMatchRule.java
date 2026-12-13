package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DomainMatchRule implements Rule {

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        String host = TextUtil.extractHost(data.website());
        String email = data.email();
        if ((email == null || email.isBlank()) && data.emails() != null && !data.emails().isEmpty()) {
            email = data.emails().get(0);
        }

        String emailDomain = TextUtil.emailDomain(email);
        if (host == null || emailDomain == null) {
            return Optional.empty();
        }

        String webBase = TextUtil.baseDomain(host);
        String mailBase = TextUtil.baseDomain(emailDomain);
        if (webBase != null && !webBase.equals(mailBase)) {
            return Optional.of(new RuleFlag(
                    "R005",
                    "Sender email domain does not match company website",
                    Severity.HIGH,
                    "Email: " + email + " vs Website: " + host,
                    "The sender email domain (" + mailBase + ") differs from the claimed company domain (" + webBase + "). Verify with official company channels.",
                    "DOMAIN_CHECK"
            ));
        }
        return Optional.empty();
    }
}
