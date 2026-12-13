package com.offerlens.rules;

public enum Severity {
    CRITICAL(25), HIGH(16), MEDIUM(10), LOW(5);

    private final int weight;

    Severity(int weight) {
        this.weight = weight;
    }

    public int weight() {
        return weight;
    }
}
