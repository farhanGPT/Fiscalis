package com.fiscalis.ui.components;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/** Dashboard tile: tinted icon circle, label, big value and an optional caption. */
public class StatCard extends Card {

    private final Label value = new Label();
    private final Label caption = new Label();
    private final StackPane iconCircle = new StackPane();
    private final String iconLiteral;
    private Variant variant;

    public StatCard(String iconLiteral, String label, Variant v) {
        this.iconLiteral = iconLiteral;
        getStyleClass().add("stat-card");
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        iconCircle.getStyleClass().add("icon-circle");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, l, spacer, iconCircle);
        top.setAlignment(Pos.CENTER_LEFT);
        value.getStyleClass().add("stat-value");
        caption.getStyleClass().add("stat-caption");
        caption.setWrapText(true);
        getBody().getChildren().addAll(top, value, caption);
        setVariant(v);
        setMaxWidth(Double.MAX_VALUE);
    }

    public void setVariant(Variant v) {
        if (variant != null) {
            iconCircle.getStyleClass().remove("icon-circle-" + variant.css());
        }
        variant = v;
        iconCircle.getStyleClass().add("icon-circle-" + v.css());
        iconCircle.getChildren().setAll(Icons.of(iconLiteral, 18, "icon-" + v.css()));
    }

    public void setValue(String text) {
        value.setText(text);
        value.setGraphic(null);
    }

    /** Shows a node (e.g. a StatusPill) instead of plain text as the value. */
    public void setValueNode(Node node) {
        value.setText("");
        value.setGraphic(node);
    }

    public void setCaption(String text) {
        caption.setText(text == null ? "" : text);
    }
}
