package com.fiscalis.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * The Fiscalis wordmark, identical on every page: the mini logo, then heavy black "Fiscalis" and a red full stop.
 * Only the size changes between pages.
 */
public final class Brand {

    private Brand() { }

    /** Compact wordmark for corners and the top bar. */
    public static HBox wordmark(int size) {
        return build(size, size * 1.5, size * 0.38);
    }

    /** Giant wordmark for the landing page. */
    public static HBox mega(int size) {
        return build(size, size * 0.92, size * 0.20);
    }

    private static HBox build(int size, double markSize, double gap) {
        LogoMark mark = new LogoMark(markSize);
        Label name = new Label("Fiscalis");
        name.getStyleClass().add("mega-word");
        name.setStyle("-fx-font-size: " + size + "px;");
        Label dot = new Label(".");
        dot.getStyleClass().addAll("mega-word", "mega-word-red");
        dot.setStyle("-fx-font-size: " + size + "px;");
        HBox text = new HBox(0, name, dot);
        text.setAlignment(Pos.BOTTOM_LEFT);
        HBox box = new HBox(gap, mark, text);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);
        return box;
    }
}
