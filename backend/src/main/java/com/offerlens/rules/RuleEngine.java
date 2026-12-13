package com.offerlens.rules;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RuleEngine {

    private final List<Rule> rules;

    public RuleEngine(List<Rule> rules) {
        this.rules = rules;
    }

    public List<RuleFlag> evaluate(OfferData data) {
        List<RuleFlag> flags = new ArrayList<>();
        for (Rule rule : rules) {
            rule.check(data).ifPresent(flags::add);
        }
        return flags;
    }
}
