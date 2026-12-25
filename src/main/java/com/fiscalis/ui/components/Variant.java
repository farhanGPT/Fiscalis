package com.fiscalis.ui.components;

/** Colour meaning shared by pills, stat cards, toasts and banners. */
public enum Variant {
    SUCCESS("success"),
    WARNING("warning"),
    DANGER("danger"),
    INFO("info"),
    NEUTRAL("neutral");

    private final String css;

    Variant(String css) { this.css = css; }

    /** Suffix used in style classes, e.g. "pill-" + css(). */
    public String css() { return css; }
}
