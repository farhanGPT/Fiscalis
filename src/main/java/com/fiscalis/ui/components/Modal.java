package com.fiscalis.ui.components;

import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Custom overlay dialog (dim background + centred card). Esc closes it. Never uses Alert. */
public final class Modal {

    private static Runnable onClose;

    private Modal() { }

    public static void show(Node content) {
        show(content, 520, null);
    }

    public static void show(Node content, double width, Runnable whenClosed) {
        StackPane layer = UiRoot.modalLayer();
        if (layer == null) {
            return;
        }
        onClose = whenClosed;
        VBox card = new VBox(content);
        card.getStyleClass().add("modal-card");
        card.setMaxWidth(width);
        card.setPrefWidth(width);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        StackPane backdrop = new StackPane(card);
        backdrop.getStyleClass().add("modal-backdrop");
        backdrop.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                close();
            }
        });
        layer.getChildren().setAll(backdrop);
        layer.setMouseTransparent(false);
        backdrop.requestFocus();
    }

    public static void close() {
        StackPane layer = UiRoot.modalLayer();
        if (layer == null) {
            return;
        }
        layer.getChildren().clear();
        layer.setMouseTransparent(true);
        Runnable r = onClose;
        onClose = null;
        if (r != null) {
            r.run();
        }
    }

    public static boolean isOpen() {
        return UiRoot.modalLayer() != null && !UiRoot.modalLayer().getChildren().isEmpty();
    }
}
