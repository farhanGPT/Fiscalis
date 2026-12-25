package com.fiscalis.domain;

public enum NoticeSection {
    SECTION_177("Section 177", "177", "Audit"),
    SECTION_122("Section 122", "122", "Amendment of assessment");

    private final String label;
    private final String number;
    private final String title;

    NoticeSection(String label, String number, String title) {
        this.label = label;
        this.number = number;
        this.title = title;
    }

    public String label() { return label; }
    public String number() { return number; }
    public String title() { return title; }
}
