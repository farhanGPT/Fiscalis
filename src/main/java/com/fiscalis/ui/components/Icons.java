package com.fiscalis.ui.components;

import org.kordamp.ikonli.javafx.FontIcon;

/** Creates FontAwesome 5 icons; an unknown literal falls back to a circle instead of crashing. */
public final class Icons {

    private Icons() { }

    public static FontIcon of(String literal, int size) {
        FontIcon icon;
        try {
            icon = new FontIcon(literal);
        } catch (RuntimeException e) {
            System.err.println("Unknown icon " + literal);
            icon = new FontIcon("fas-circle");
        }
        icon.setIconSize(size);
        return icon;
    }

    public static FontIcon of(String literal, int size, String styleClass) {
        FontIcon icon = of(literal, size);
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    /** Used by the startup smoke check to report icon literals that do not exist. */
    public static boolean exists(String literal) {
        try {
            new FontIcon(literal);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
