package com.fiscalis.ui.shell;

import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/** Amber strip "Working as: <client>" shown while a consultant has a client open. */
public class WorkingAsBanner extends HBox {

    private final Label text = new Label();

    public WorkingAsBanner(Runnable onExit) {
        getStyleClass().add("working-as");
        GhostButton exit = new GhostButton("Exit client", "fas-door-open");
        exit.setOnAction(e -> onExit.run());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        text.setStyle("-fx-font-weight: bold;");
        getChildren().addAll(Icons.of("fas-user-tie", 15, "icon-warning"), text, spacer, exit);
        showClient(null, null);
    }

    public void showClient(String name, String ntn) {
        boolean visible = name != null;
        setVisible(visible);
        setManaged(visible);
        if (visible) {
            text.setText("Working as: " + name + (ntn == null ? "" : "  (NTN " + ntn + ")"));
        }
    }
}
