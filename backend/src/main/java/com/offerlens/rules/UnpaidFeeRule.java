package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class UnpaidFeeRule implements Rule {

    private static final Pattern SAME_SENTENCE_RE = Pattern.compile(
            "(?:unpaid\\s+internship|no\\s+stipend|without\\s+stipend).{0,120}(?:fee|deposit|charge|purchase|pay\\s+(?:₹|inr|rs\\.?))",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        return TextUtil.findMatch(data.text(), SAME_SENTENCE_RE, true)
                .map(ev -> new RuleFlag(
                        "R009",
                        "Unpaid internship paired with candidate payment in same clause",
                        Severity.HIGH,
                        ev,
                        "An unpaid internship alone is not proof of fraud, but requiring candidate payments alongside unpaid work is a strong warning sign.",
                        "DOCUMENT_TEXT"
                ));
    }
}
