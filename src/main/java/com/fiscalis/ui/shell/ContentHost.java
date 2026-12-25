package com.fiscalis.ui.shell;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;

/** Centre area of the shell. Keeps navigation motion outside each form. */
public class ContentHost extends StackPane {

    public ContentHost() {
        getStyleClass().add("content-host");
    }

    public void setContent(Node view) {
        getChildren().setAll(view);
        com.fiscalis.ui.components.FilingDesk.enter(view);
    }
}

