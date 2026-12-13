package com.offerlens.rules;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class ChatRule implements Rule {

    private static final Pattern RE = Pattern.compile(
            "(wa\\.me/|chat\\.whatsapp\\.com|t\\.me/|contact\\s+(?:only\\s+)?(?:on|via)\\s+(?:whatsapp|telegram)|" +
            "whatsapp\\s+(?:hr|group)|telegram\\s+@)",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public Optional<RuleFlag> check(OfferData data) {
        return TextUtil.findMatch(data.text(), RE, false)
                .map(ev -> new RuleFlag(
                        "R006",
                        "Unofficial WhatsApp or Telegram recruitment channel",
                        Severity.MEDIUM,
                        ev,
                        "Conducting official offer onboarding exclusively over WhatsApp or Telegram is a common indicator of unverified recruiters.",
                        "DOCUMENT_TEXT"
                ));
    }
}
