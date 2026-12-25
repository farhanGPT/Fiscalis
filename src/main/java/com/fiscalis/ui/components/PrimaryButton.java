package com.fiscalis.ui.components;

import javafx.scene.control.Button;

/** The one emerald-filled action of a screen. setLoading(true) shows a spinner and disables it. */
public class PrimaryButton extends Button {

    public PrimaryButton(String text) {
        this(text, null);
    }

    public PrimaryButton(String text, String icon) {
        super(text);
        getStyleClass().add("btn-primary");
        ButtonMotion.attach(this);
        if (icon != null) {
            setGraphic(Icons.of(icon, 14));
        }
    }

    public void setLoading(boolean loading) {
        ButtonLoading.apply(this, loading);
    }
}
