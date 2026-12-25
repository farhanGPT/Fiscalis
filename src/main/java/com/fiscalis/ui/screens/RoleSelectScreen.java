package com.fiscalis.ui.screens;

import com.fiscalis.domain.UserRole;


import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.FilingDesk;
import com.fiscalis.ui.components.TaxPoster;
import javafx.animation.TranslateTransition;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.function.Consumer;

public class RoleSelectScreen extends StackPane {
    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
    private final TaxPoster poster = new TaxPoster();
    private final VBox choices = new VBox();
    private final boolean motion = !Boolean.getBoolean("fiscalis.reduceMotion");
    private HBox current;
    private TranslateTransition arrow;

    public RoleSelectScreen(Consumer<UserRole> onRole, Consumer<InfoScreen.Kind> onInfo, Runnable onBack) {
        getStyleClass().add("page-bg");
        Label title = new Label("Who is signing in");
        title.getStyleClass().add("desk-title");
        Label question = new Label("?");
        question.getStyleClass().addAll("desk-title", "mega-word-red");
        HBox heading = new HBox(title, question);
        heading.setAlignment(Pos.BASELINE_LEFT);
        choices.getChildren().addAll(
                choice(UserRole.TAXPAYER, "fas-file-invoice-dollar", "role-blue",
                        "File my return, declare wealth and pay tax.", onRole),
                choice(UserRole.CONSULTANT, "fas-briefcase", "role-red",
                        "Register NTNs and file returns for my clients.", onRole),
                choice(UserRole.FBR_OFFICER, "fas-gavel", "role-ink",
                        "Review returns, flag audits and issue notices.", onRole));
        VBox index = new VBox(30, heading, choices);
        index.setAlignment(Pos.CENTER_LEFT);
        index.setMinWidth(520);
        getChildren().add(new FilingDesk(onBack, index, poster, links(onInfo)));
    }

    static HBox links(Consumer<InfoScreen.Kind> onInfo) {
        return new HBox(26,
                link("Privacy Policy", () -> onInfo.accept(InfoScreen.Kind.PRIVACY)),
                link("Help & FAQs", () -> onInfo.accept(InfoScreen.Kind.HELP)),
                link("Contact Us", () -> onInfo.accept(InfoScreen.Kind.CONTACT)));
    }

    private HBox choice(UserRole role, String icon, String colour, String description, Consumer<UserRole> onRole) {
        StackPane symbol = new StackPane(Icons.of(icon, 26));
        symbol.getStyleClass().add("desk-icon");
        Label name = new Label(role.label());
        name.getStyleClass().add("desk-name");
        Label detail = new Label(description);
        detail.getStyleClass().add("desk-detail");
        detail.setWrapText(true);
        HBox row = new HBox(20, symbol, new VBox(3, name, detail), spacer(), Icons.of("fas-arrow-right", 19));
        row.getStyleClass().addAll("role-card", colour);
        row.setFocusTraversable(true);
        row.setAccessibleRole(AccessibleRole.BUTTON);
        row.setAccessibleText(role.label() + ". " + description);
        row.setOnMouseEntered(e -> preview(row, role));
        row.focusedProperty().addListener((o, old, focused) -> {
            if (focused) preview(row, role);
        });
        row.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                preview(row, role);
                onRole.accept(role);
            }
        });
        row.setOnKeyPressed(e -> {
            int index = choices.getChildren().indexOf(row);
            switch (e.getCode()) {
                case ENTER, SPACE -> onRole.accept(role);
                case UP, DOWN -> {
                    int offset = e.getCode() == KeyCode.UP ? -1 : 1;
                    choices.getChildren().get(Math.floorMod(index + offset, choices.getChildren().size())).requestFocus();
                }
                default -> { return; }
            }
            e.consume();
        });
        if (current == null) preview(row, role);
        return row;
    }

    private void preview(HBox row, UserRole role) {
        if (current == row) return;
        if (current != null) {
            if (arrow != null) arrow.stop();
            current.pseudoClassStateChanged(CURRENT, false);
            current.getChildren().getLast().setTranslateX(0);
        }
        current = row;
        row.pseudoClassStateChanged(CURRENT, true);
        if (motion) arrow = slide(row.getChildren().getLast(), 7, 150);
        poster.showRole(role, motion);
    }

    private static TranslateTransition slide(Node node, double x, int millis) {
        TranslateTransition move = new TranslateTransition(Duration.millis(millis), node);
        move.setToX(x);
        move.play();
        return move;
    }

    private static Region spacer() {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        return space;
    }

    private static Button link(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("desk-link");
        button.setOnAction(e -> action.run());
        if (!Boolean.getBoolean("fiscalis.reduceMotion")) button.hoverProperty().addListener((o, old, hover) -> slide(button, hover ? 4 : 0, 130));
        return button;
    }
}
