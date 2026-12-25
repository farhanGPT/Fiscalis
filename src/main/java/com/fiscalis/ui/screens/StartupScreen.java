package com.fiscalis.ui.screens;

import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PrimaryButton;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Shown (with a Retry button) when MySQL cannot be reached. Static, no spinner. */
public class StartupScreen extends VBox {

    public StartupScreen() {
        getStyleClass().add("splash");
        Label text = new Label("Preparing your workspace...");
        text.getStyleClass().add("lede");
        getChildren().add(text);
    }

    public static VBox error(String details, Runnable onRetry) {
        VBox box = new VBox();
        box.getStyleClass().add("splash");
        Label title = new Label("Cannot reach MySQL");
        title.getStyleClass().add("mega-title");
        title.setStyle("-fx-font-size: 40px;");
        Label hint = new Label("Check db.properties and that the MySQL service is running.");
        hint.getStyleClass().add("lede");
        hint.setStyle("-fx-font-size: 16px;");
        Label detail = new Label(details);
        detail.setWrapText(true);
        detail.setMaxWidth(560);
        detail.getStyleClass().add("muted");
        PrimaryButton retry = new PrimaryButton("Retry", "fas-redo");
        retry.setOnAction(e -> onRetry.run());
        box.getChildren().addAll(Icons.of("fas-database", 48, "icon-danger"), title, hint, detail, retry);
        return box;
    }
}
