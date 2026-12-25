package com.fiscalis.domain;

public enum TaxpayerCategory {
    SALARIED("Salaried"),
    BUSINESS("Business"),
    IT_FREELANCE_EXPORT("IT & Freelance Export");

    private final String label;

    TaxpayerCategory(String label) { this.label = label; }

    public String label() { return label; }

    @Override
    public String toString() { return label; }
}
