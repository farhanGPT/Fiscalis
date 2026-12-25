package com.fiscalis.ui.components;

import javafx.scene.control.Button;

/** White bordered button for secondary actions. */
public class SecondaryButton extends Button {

    public SecondaryButton(String text) {
        this(text, null);
    }

    public SecondaryButton(String text, String icon) {
        super(text);
        getStyleClass().add("btn-secondary");
        ButtonMotion.attach(this);
        if (icon != null) {
            setGraphic(Icons.of(icon, 14));
        }
    }

    public void setLoading(boolean loading) {
        ButtonLoading.apply(this, loading);
    }
}
