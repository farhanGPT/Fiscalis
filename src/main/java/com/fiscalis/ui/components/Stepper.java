package com.fiscalis.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Horizontal numbered steps: done = emerald check, current = emerald ring, upcoming = grey. */
public class Stepper extends HBox {

    private final List<String> labels = new ArrayList<>();
    private IntConsumer onStepClicked;
    private int current;

    public Stepper(String... stepLabels) {
        super(10);
        setAlignment(Pos.CENTER_LEFT);
        for (String s : stepLabels) {
            labels.add(s);
        }
        setCurrent(0);
    }

    public void onStepClicked(IntConsumer callback) {
        this.onStepClicked = callback;
    }

    public int getCurrent() {
        return current;
    }

    public void setCurrent(int index) {
        current = index;
        getChildren().clear();
        for (int i = 0; i < labels.size(); i++) {
            StackPane circle = new StackPane();
            circle.getStyleClass().add("step-circle");
            Label label = new Label(labels.get(i));
            label.getStyleClass().add("step-label");
            if (i < index) {
                circle.getStyleClass().add("step-done");
                circle.getChildren().add(Icons.of("fas-check", 12, "icon-on-dark"));
                circle.getChildren().get(0).setStyle("-fx-icon-color: white;");
            } else if (i == index) {
                circle.getStyleClass().add("step-current");
                circle.getChildren().add(new Label(String.valueOf(i + 1)));
                circle.getChildren().get(0).setStyle("-fx-text-fill: #EE2B22; -fx-font-weight: bold;");
                label.getStyleClass().add("step-label-active");
            } else {
                circle.getStyleClass().add("step-upcoming");
                circle.getChildren().add(new Label(String.valueOf(i + 1)));
                circle.getChildren().get(0).setStyle("-fx-text-fill: #5B5B63; -fx-font-weight: bold;");
            }
            HBox step = new HBox(8, circle, label);
            step.setAlignment(Pos.CENTER_LEFT);
            final int target = i;
            step.setOnMouseClicked(e -> {
                if (onStepClicked != null) {
                    onStepClicked.accept(target);
                }
            });
            step.setStyle("-fx-cursor: hand;");
            getChildren().add(step);
            if (i < labels.size() - 1) {
                Region line = new Region();
                line.getStyleClass().addAll("step-line", i < index ? "step-line-done" : "");
                line.setMinWidth(30);
                HBox.setHgrow(line, Priority.ALWAYS);
                getChildren().add(line);
            }
        }
    }
}
