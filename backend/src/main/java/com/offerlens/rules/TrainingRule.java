package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class TrainingRule implements Rule {

    private static final Pattern RE = Pattern.compile(
            "(training\\s+(?:kit\\s+)?fee|certification\\s+fee|purchase\\s+our\\s+(?:training|project)|" +
            "mandatory\\s+(?:training|starter)\\s+kit|paid\\s+bootcamp\\s+costing|buy\\s+training\\s+course)",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        return TextUtil.findMatch(data.text(), RE, true)
                .map(ev -> new RuleFlag(
                        "R003",
                        "Mandatory training or kit purchase fee",
                        Severity.HIGH,
                        ev,
                        "Requiring candidates to pay for training kits, courses, or certificates before joining is a strong fraud indicator.",
                        "DOCUMENT_TEXT"
                ));
    }
}
