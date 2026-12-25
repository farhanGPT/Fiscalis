package com.fiscalis.ui.components;

import javafx.scene.control.Button;

/** Crimson button for destructive or serious actions. */
public class DangerButton extends Button {

    public DangerButton(String text) {
        this(text, null);
    }

    public DangerButton(String text, String icon) {
        super(text);
        getStyleClass().add("btn-danger");
        ButtonMotion.attach(this);
        if (icon != null) {
            setGraphic(Icons.of(icon, 14));
        }
    }

    public void setLoading(boolean loading) {
        ButtonLoading.apply(this, loading);
    }
}
