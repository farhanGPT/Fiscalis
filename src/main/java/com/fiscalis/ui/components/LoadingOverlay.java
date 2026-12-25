package com.fiscalis.ui.components;

import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/** Translucent cover with a static "Loading..." tag, placed over a region while a Task runs. */
public class LoadingOverlay extends StackPane {

    public LoadingOverlay() {
        getStyleClass().add("loading-overlay");
        StackPane tag = new StackPane(new Label("Loading..."));
        tag.getStyleClass().add("loading-label");
        tag.setMaxSize(StackPane.USE_PREF_SIZE, StackPane.USE_PREF_SIZE);
        getChildren().add(tag);
        setVisible(false);
    }

    public void show() {
        setVisible(true);
        toFront();
    }

    public void hide() {
        setVisible(false);
    }
}
