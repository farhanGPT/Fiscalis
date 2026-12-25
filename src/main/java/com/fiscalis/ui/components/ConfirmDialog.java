package com.fiscalis.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Yes/no question in the custom modal, used before destructive or final actions. */
public final class ConfirmDialog {

    private ConfirmDialog() { }

    public static void ask(String title, String message, String confirmText, boolean danger, Runnable onConfirm) {
        ask(title, message, confirmText, danger, onConfirm, null);
    }

    public static void ask(String title, String message, String confirmText, boolean danger,
                           Runnable onConfirm, Runnable onCancel) {
        Label t = new Label(title);
        t.getStyleClass().add("modal-title");
        Label m = new Label(message);
        m.setWrapText(true);
        m.getStyleClass().add("muted-14");

        SecondaryButton cancel = new SecondaryButton("Cancel");
        Button ok = danger ? new DangerButton(confirmText) : new PrimaryButton(confirmText);
        cancel.setOnAction(e -> {
            Modal.close();
            if (onCancel != null) {
                onCancel.run();
            }
        });
        ok.setOnAction(e -> {
            Modal.close();
            onConfirm.run();
        });
        ok.setDefaultButton(true);
        HBox buttons = new HBox(10, cancel, ok);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox box = new VBox(14, t, m, buttons);
        Modal.show(box, 460, null);
    }

    /** Three choices (UC3 7a: Save draft / Discard / Stay). */
    public static void choose(String title, String message, String firstText, Runnable first,
                              String secondText, Runnable second, String stayText) {
        Label t = new Label(title);
        t.getStyleClass().add("modal-title");
        Label m = new Label(message);
        m.setWrapText(true);
        m.getStyleClass().add("muted-14");
        SecondaryButton stay = new SecondaryButton(stayText);
        stay.setOnAction(e -> Modal.close());
        GhostButton b2 = new GhostButton(secondText).danger();
        b2.setOnAction(e -> {
            Modal.close();
            second.run();
        });
        PrimaryButton b1 = new PrimaryButton(firstText);
        b1.setOnAction(e -> {
            Modal.close();
            first.run();
        });
        HBox buttons = new HBox(10, stay, b2, b1);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Modal.show(new VBox(14, t, m, buttons), 480, null);
    }
}
