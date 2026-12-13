package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class BondRule implements Rule {

    private static final Pattern RE = Pattern.compile(
            "([2-9]\\s*-?\\s*year\\s+(?:strict\\s+)?(?:employment\\s+)?bond|security\\s+cheque|" +
            "bond\\s+(?:penalty|amount)\\s+of\\s+(?:₹|inr|rs\\.?))",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        return TextUtil.findMatch(data.text(), RE, true)
                .map(ev -> new RuleFlag(
                        "R008",
                        "Employment bond or penalty clause present",
                        Severity.MEDIUM,
                        ev,
                        "An employment bond alone does not prove fraud, but you should review the lock-in duration and exit terms carefully before signing.",
                        "DOCUMENT_TEXT"
                ));
    }
}
