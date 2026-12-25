package com.fiscalis.ui.components;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Label + control + optional help + inline error label. */
public class FormRow extends VBox {

    private final Label error = new Label();
    private final Node control;

    public FormRow(String label, Node control) {
        this(label, control, null);
    }

    public FormRow(String label, Node control, String help) {
        super(5);
        this.control = control;
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        getChildren().addAll(l, control);
        if (help != null) {
            Label h = new Label(help);
            h.getStyleClass().add("field-help");
            h.setWrapText(true);
            getChildren().add(h);
        }
        error.getStyleClass().add("field-error");
        error.setWrapText(true);
        error.setManaged(false);
        error.setVisible(false);
        getChildren().add(error);
    }

    public void setError(String message) {
        error.setText(message);
        error.setManaged(true);
        error.setVisible(true);
        if (!control.getStyleClass().contains("invalid")) {
            control.getStyleClass().add("invalid");
        }
    }

    public void clearError() {
        error.setManaged(false);
        error.setVisible(false);
        control.getStyleClass().remove("invalid");
    }

    public Node getControl() {
        return control;
    }
}
