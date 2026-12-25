package com.fiscalis.ui.components;

import com.fiscalis.domain.UserRole;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Page heading: title, subtitle and a slot on the right for actions. */
public class SectionHeader extends HBox {

    private final HBox actions = new HBox(10);
    private final Label title = new Label();
    private final Label subtitle = new Label();

    public SectionHeader(String titleText, String subtitleText) {
        super(16);
        getStyleClass().add("section-head");
        setAlignment(Pos.CENTER_LEFT);
        title.setText(titleText);
        title.getStyleClass().add("page-title");
        subtitle.setText(subtitleText == null ? "" : subtitleText);
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);
        VBox texts = new VBox(4, title, subtitle);
        texts.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        actions.setAlignment(Pos.CENTER_RIGHT);
        getChildren().addAll(texts, spacer, actions);
    }

    /** A cropped copy of the file selected at sign-in marks each role's home. */
    public void showWorkspace(UserRole role) {
        getStyleClass().add("workspace-head");

        TaxPoster print = new TaxPoster();
        print.setMinSize(146, 146);
        print.setPrefSize(146, 146);
        print.setMaxSize(146, 146);
        print.showRole(role, !Boolean.getBoolean("fiscalis.reduceMotion"));
        getChildren().add(print);
    }

    public void addAction(Node node) {
        actions.getChildren().add(node);
    }

    public void setTitle(String text) {
        title.setText(text);
    }

    public void setSubtitle(String text) {
        subtitle.setText(text);
    }

    public HBox getActions() {
        return actions;
    }
}
