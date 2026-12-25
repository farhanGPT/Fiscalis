package com.fiscalis.domain;

public enum AssetCategory {
    PROPERTY("Property"),
    VEHICLE("Vehicle"),
    BANK_ACCOUNT("Bank Account"),
    CASH("Cash");

    private final String label;

    AssetCategory(String label) { this.label = label; }

    public String label() { return label; }

    @Override
    public String toString() { return label; }
}
