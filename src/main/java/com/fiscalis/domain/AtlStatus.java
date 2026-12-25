package com.fiscalis.domain;

/** Active Taxpayer List status. */
public enum AtlStatus {
    NON_FILER("Non-Filer"),
    FILER("Filer");

    private final String label;

    AtlStatus(String label) { this.label = label; }

    public String label() { return label; }
}
