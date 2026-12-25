package com.fiscalis.ui.components;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Message shown at the top right; it simply appears and is removed after 3.5 seconds (no animation). */
public final class Toast {

    private Toast() { }

    public static void show(String message, Variant variant) {
        show(UiRoot.toastLayer(), message, variant);
    }

    public static void show(StackPane layer, String message, Variant variant) {
        if (layer == null) {
            System.out.println("[toast] " + message);
            return;
        }
        Async.ui(() -> display(layer, message, variant));
    }

    private static void display(StackPane layer, String message, Variant variant) {
        String icon;
        String css;
        switch (variant) {
            case SUCCESS:
                icon = "fas-check-circle";
                css = "success";
                break;
            case DANGER:
                icon = "fas-times-circle";
                css = "error";
                break;
            case WARNING:
                icon = "fas-exclamation-triangle";
                css = "warning";
                break;
            default:
                icon = "fas-info-circle";
                css = "info";
                break;
        }
        Label text = new Label(message);
        text.setWrapText(true);
        HBox box = new HBox(10, Icons.of(icon, 18, "icon-" + variant.css()), text);
        box.getStyleClass().addAll("toast", "toast-" + css);
        box.setMaxHeight(HBox.USE_PREF_SIZE);
        StackPane.setAlignment(box, Pos.TOP_RIGHT);
        // stack several toasts below each other
        StackPane.setMargin(box, new Insets(20 + layer.getChildren().size() * 70, 24, 0, 0));
        layer.getChildren().add(box);

        // a plain timer (not a visual effect): the toast disappears after 3.5 seconds
        PauseTransition wait = new PauseTransition(Duration.millis(3500));
        wait.setOnFinished(e -> layer.getChildren().remove(box));
        wait.play();
    }
}
