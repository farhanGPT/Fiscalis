package com.fiscalis.ui.components;

import javafx.animation.TranslateTransition;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Keeps the mark and the print aligned as the visitor moves through sign-in. */
public final class FilingDesk extends StackPane {
    public FilingDesk(Runnable onBack, Region left, TaxPoster poster, HBox footer) {
        Button back = new Button("Back");
        back.getStyleClass().addAll("desk-link", "back-link");
        back.setGraphic(Icons.of("fas-arrow-left", 14));
        back.setVisible(onBack != null);
        if (onBack != null) back.setOnAction(e -> onBack.run());
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(back, space, Brand.wordmark(30));
        header.setAlignment(Pos.CENTER_LEFT);

        left.setMinWidth(520);
        left.setPrefWidth(540);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox body = new HBox(76, left, poster);
        // Anchor the poster to the same right edge as the wordmark and footer.
        poster.prefWidthProperty().bind(Bindings.min(
                body.widthProperty().subtract(76).multiply(0.48), body.heightProperty()));
        poster.setMaxWidth(Region.USE_PREF_SIZE);
        poster.maxHeightProperty().bind(poster.widthProperty());
        body.setAlignment(Pos.CENTER);
        VBox.setVgrow(body, Priority.ALWAYS);
        footer.getStyleClass().add("desk-footer");
        footer.setMinHeight(48);
        footer.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(18, header, body, footer);
        content.setMaxSize(1500, 960);
        content.setPadding(new Insets(28, 64, 24, 64));
        getChildren().addAll(new GridBackground(), content);
        enter(left);
    }

    public static void enter(Node node) {
        if (Boolean.getBoolean("fiscalis.reduceMotion")) return;
        TranslateTransition slide = new TranslateTransition(Duration.millis(210), node);
        slide.setFromX(-16);
        slide.setToX(0);
        slide.play();
    }
}
