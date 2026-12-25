package com.fiscalis.ui.components;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Big muted icon, title, message and an optional action button. */
public class EmptyState extends VBox {

    public EmptyState(String icon, String title, String message) {
        this(icon, title, message, null);
    }

    public EmptyState(String icon, String title, String message, Button action) {
        getStyleClass().add("empty-state");
        Label t = new Label(title);
        t.getStyleClass().add("empty-title");
        Label m = new Label(message);
        m.getStyleClass().add("muted-14");
        m.setWrapText(true);
        m.setMaxWidth(420);
        m.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        m.setAlignment(javafx.geometry.Pos.CENTER);
        getChildren().addAll(Icons.of(icon, 48, "icon-muted"), t, m);
        if (action != null) {
            getChildren().add(action);
        }
    }
}
