package com.fiscalis.ui.components;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/** Full-width coloured message strip (read-only notice, blocking error, warning). */
public class Banner extends HBox {

    private final Label text = new Label();
    private Variant variant;

    public Banner(String icon, String message, Variant v) {
        getStyleClass().add("banner");
        text.setText(message);
        text.setWrapText(true);
        HBox.setHgrow(text, Priority.ALWAYS);
        text.setMaxWidth(Double.MAX_VALUE);
        getChildren().addAll(Icons.of(icon, 16, "icon-" + v.css()), text);
        setVariant(v);
    }

    public void setVariant(Variant v) {
        if (variant != null) {
            getStyleClass().remove("banner-" + variant.css());
        }
        variant = v;
        getStyleClass().add("banner-" + v.css());
    }

    public void setMessage(String message) {
        text.setText(message);
    }

    public void addAction(Node node) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.NEVER);
        getChildren().add(node);
    }

    /** Hides and removes from layout (for banners that come and go). */
    public void showIf(boolean visible) {
        setVisible(visible);
        setManaged(visible);
    }
}
