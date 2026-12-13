package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class EmailRule implements Rule {

    public static final Set<String> FREE_DOMAINS = Set.of(
            "gmail.com", "outlook.com", "yahoo.com", "hotmail.com",
            "rediffmail.com", "proton.me", "protonmail.com", "icloud.com", "yandex.com"
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        List<String> list = new ArrayList<>();
        if (data.email() != null && !data.email().isBlank()) {
            list.add(data.email().trim());
        }
        if (data.emails() != null) {
            list.addAll(data.emails());
        }

        for (String email : list) {
            String domain = TextUtil.emailDomain(email);
            if (domain != null && FREE_DOMAINS.contains(domain)) {
                return Optional.of(new RuleFlag(
                        "R004",
                        "Free webmail address used for recruiter contact",
                        Severity.LOW,
                        email,
                        "A free email provider (" + domain + ") is a weak risk signal on its own, but official corporate offers usually come from a company domain.",
                        "SENDER_EMAIL"
                ));
            }
        }
        return Optional.empty();
    }
}
