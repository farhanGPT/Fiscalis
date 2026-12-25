package com.fiscalis.ui.components;

import javafx.scene.control.Label;

/** Small rounded label for statuses (ATL, return state, payment status). */
public class StatusPill extends Label {

    private Variant variant;

    public StatusPill(String text, Variant v) {
        super(text);
        getStyleClass().add("pill");
        setVariant(v);
    }

    public void setVariant(Variant v) {
        if (variant != null) {
            getStyleClass().remove("pill-" + variant.css());
        }
        variant = v;
        getStyleClass().add("pill-" + v.css());
    }

    public void set(String text, Variant v) {
        setText(text);
        setVariant(v);
    }

    /** The colour used for each return state everywhere in the app. */
    public static Variant forState(String stateName) {
        if (stateName == null) {
            return Variant.NEUTRAL;
        }
        switch (stateName) {
            case "Draft":
                return Variant.NEUTRAL;
            case "Submitted":
                return Variant.INFO;
            case "Under Audit":
                return Variant.WARNING;
            case "Notice Issued":
                return Variant.DANGER;
            default:
                return Variant.NEUTRAL;
        }
    }
}
