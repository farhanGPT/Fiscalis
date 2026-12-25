package com.fiscalis.domain;

public enum PaymentStatus {
    UNPAID("Unpaid"),
    PAID("Paid"),
    PENDING_RECONCILIATION("Pending reconciliation");

    private final String label;

    PaymentStatus(String label) { this.label = label; }

    public String label() { return label; }
}
