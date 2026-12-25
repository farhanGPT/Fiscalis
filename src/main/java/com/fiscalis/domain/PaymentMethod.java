package com.fiscalis.domain;

public enum PaymentMethod {
    ONLINE_BANKING("Online Banking"),
    ATM("ATM");

    private final String label;

    PaymentMethod(String label) { this.label = label; }

    public String label() { return label; }
}
