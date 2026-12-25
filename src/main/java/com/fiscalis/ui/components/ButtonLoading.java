package com.fiscalis.ui.components;

import javafx.scene.control.Button;

/** Shared "busy" behaviour for all button types: shows "Please wait..." and is disabled (no spinner). */
final class ButtonLoading {

    private ButtonLoading() { }

    static void apply(Button b, boolean loading) {
        if (loading) {
            if (!b.getProperties().containsKey("busy")) {
                b.getProperties().put("busy", Boolean.TRUE);
                b.getProperties().put("normalGraphic", b.getGraphic());
                b.getProperties().put("normalText", b.getText());
            }
            b.setGraphic(null);
            b.setText("Please wait...");
            b.setDisable(true);
        } else {
            if (b.getProperties().remove("busy") != null) {
                Object g = b.getProperties().remove("normalGraphic");
                Object t = b.getProperties().remove("normalText");
                b.setGraphic(g instanceof javafx.scene.Node ? (javafx.scene.Node) g : null);
                if (t instanceof String) {
                    b.setText((String) t);
                }
            }
            b.setDisable(false);
        }
    }
}
