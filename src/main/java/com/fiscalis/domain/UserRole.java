package com.fiscalis.domain;

public enum UserRole {
    TAXPAYER("Taxpayer"),
    CONSULTANT("Tax Consultant"),
    FBR_OFFICER("FBR Officer");

    private final String label;

    UserRole(String label) { this.label = label; }

    public String label() { return label; }
}
