package com.fiscalis.ui.components;

import javafx.scene.control.Button;

/** Text-only button (links, small row actions). Add "btn-ghost-danger" or "btn-ghost-muted" for colour. */
public class GhostButton extends Button {

    public GhostButton(String text) {
        this(text, null);
    }

    public GhostButton(String text, String icon) {
        super(text);
        getStyleClass().add("btn-ghost");
        ButtonMotion.attach(this);
        if (icon != null) {
            setGraphic(Icons.of(icon, 13));
        }
    }

    public GhostButton danger() {
        getStyleClass().add("btn-ghost-danger");
        return this;
    }

    public GhostButton muted() {
        getStyleClass().add("btn-ghost-muted");
        return this;
    }

    public void setLoading(boolean loading) {
        ButtonLoading.apply(this, loading);
    }
}
