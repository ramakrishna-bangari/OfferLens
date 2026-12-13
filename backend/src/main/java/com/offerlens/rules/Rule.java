package com.offerlens.rules;

import java.util.Optional;

public interface Rule {
    Optional<RuleFlag> check(OfferData data);
}
