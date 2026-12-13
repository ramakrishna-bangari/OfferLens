package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class FeeRule implements Rule {

    private static final Pattern RE = Pattern.compile(
            "(registration\\s+fee|registration\\s+charge|seat\\s+booking|portal\\s+activation\\s+fee|" +
            "processing\\s+fee|documentation\\s+fee|joining\\s+fee|unlock\\s+your\\s+signed\\s+offer|" +
            "pay\\s+(?:₹|inr|rs\\.?|\\$)\\s?[0-9]+)",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        return TextUtil.findMatch(data.text(), RE, true)
                .map(ev -> new RuleFlag(
                        "R001",
                        "Upfront registration or processing fee requested",
                        Severity.CRITICAL,
                        ev,
                        "Legitimate employers never ask candidates to pay a registration, seat-booking, or offer-release fee.",
                        "DOCUMENT_TEXT"
                ));
    }
}
