package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class DepositRule implements Rule {

    private static final Pattern RE = Pattern.compile(
            "(security\\s+deposit|caution\\s+money|caution\\s+deposit|refundable\\s+deposit|" +
            "laptop\\s+(?:deposit|insurance)|sim\\s+card\\s+and\\s+badge)",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        return TextUtil.findMatch(data.text(), RE, true)
                .map(ev -> new RuleFlag(
                        "R002",
                        "Security or equipment deposit requested",
                        Severity.CRITICAL,
                        ev,
                        "Demanding a 'refundable' security or laptop deposit before onboarding is a classic job scam pattern.",
                        "DOCUMENT_TEXT"
                ));
    }
}
