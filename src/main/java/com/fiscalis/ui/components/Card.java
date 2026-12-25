package com.fiscalis.ui.components;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** White rounded card with an optional title row; put content in getBody(). */
public class Card extends VBox {

    private final VBox body = new VBox(12);
    private final HBox titleRow = new HBox(10);

    public Card() {
        getStyleClass().add("card");
        getChildren().add(body);
    }

    public Card(String title) {
        this();
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        titleRow.setAlignment(Pos.CENTER_LEFT);
        titleRow.getChildren().add(t);
        getChildren().add(0, titleRow);
    }

    /** Adds a node at the right end of the title row (e.g. a button or pill). */
    public void addTitleAction(Node node) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        titleRow.getChildren().addAll(spacer, node);
    }

    public VBox getBody() {
        return body;
    }
}
