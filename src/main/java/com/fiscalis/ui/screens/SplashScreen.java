package com.fiscalis.ui.screens;

import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.Brand;
import com.fiscalis.ui.components.ButtonMotion;
import com.fiscalis.ui.components.GridBackground;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PosterArt;
import com.fiscalis.ui.components.TaxPoster;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.function.Consumer;

/** The filing guide previews each document before the visitor picks a role. */
public class SplashScreen extends StackPane {
    private final Button cont = new Button("Preparing workspace...");
    private final TaxPoster preview = new TaxPoster();
    private final boolean motion = !Boolean.getBoolean("fiscalis.reduceMotion");
    private final FadeTransition reveal = new FadeTransition(Duration.millis(140), preview);

    public SplashScreen(Runnable onContinue) {
        this(onContinue, null);
    }

    public SplashScreen(Runnable onContinue, Consumer<InfoScreen.Kind> onInfo) {
        getStyleClass().addAll("page-bg", "welcome");
        Label title = new Label("Your tax year");
        title.getStyleClass().add("welcome-title");
        Label stop = new Label(".");
        stop.getStyleClass().addAll("welcome-title", "mega-word-red");
        HBox heading = new HBox(title, stop);
        heading.setAlignment(Pos.BASELINE_LEFT);

        Label intro = new Label("Manage returns, wealth statements and payments.");
        intro.getStyleClass().add("welcome-copy");
        intro.setWrapText(true);
        intro.setMaxWidth(Double.MAX_VALUE);

        VBox tasks = new VBox(
                task("Tax return", "Form 114", "Report your income and deductions.", "INCOME TAX RETURN", "114"),
                task("Wealth statement", "Form 116", "Reconcile your assets and liabilities.", "WEALTH STATEMENT", "116"),
                task("Payments", "PSID", "Create payment slips and download receipts.", "PAYMENT SLIP", "PSID"));
        tasks.getStyleClass().add("welcome-tasks");
        tasks.setMaxWidth(Double.MAX_VALUE);
        cont.getStyleClass().add("cta");
        cont.setGraphic(Icons.of("fas-arrow-right", 16));
        cont.setContentDisplay(ContentDisplay.RIGHT);
        cont.setGraphicTextGap(22);
        if (motion) ButtonMotion.attach(cont);
        cont.setDisable(true);
        cont.setDefaultButton(true);
        cont.setOnAction(e -> onContinue.run());
        VBox left = new VBox(24, new VBox(6, heading, intro), tasks, cont);
        left.setAlignment(Pos.CENTER_LEFT);
        left.setMinWidth(480);
        left.setPrefWidth(540);
        HBox.setHgrow(left, Priority.ALWAYS);
        VBox.setMargin(cont, new Insets(8, 0, 6, 0));

        VBox right = artwork();
        HBox body = new HBox(76, left, right);
        // The poster has a fixed aspect ratio. Size its column to the actual print,
        // leaving the filing rows to absorb the extra width on wide displays.
        var available = Bindings.min(body.heightProperty(), 744).subtract(160);
        right.prefWidthProperty().bind(available.multiply(PosterArt.W / PosterArt.H));
        right.setMaxWidth(Region.USE_PREF_SIZE);
        body.setAlignment(Pos.CENTER);
        VBox.setVgrow(body, Priority.ALWAYS);
        HBox footer = onInfo == null ? new HBox() : RoleSelectScreen.links(onInfo);
        footer.getStyleClass().add("desk-footer");
        footer.setMinHeight(48);
        footer.disableProperty().bind(cont.disableProperty());
        VBox content = new VBox(18, body, footer);
        content.setMaxSize(1500, 960);
        content.setPadding(new Insets(36, 64, 24, 64));
        getChildren().addAll(new GridBackground(), content);
    }

    private VBox artwork() {
        PosterArt original = new PosterArt();
        StackPane print = new StackPane(new Group(original), preview);
        print.setMinSize(0, 0);
        print.setPrefSize(514, 514);
        preview.setMinSize(0, 0);
        preview.setOpacity(0);
        var scale = Bindings.min(print.widthProperty().divide(PosterArt.W),
                print.heightProperty().divide(PosterArt.H));
        original.scaleXProperty().bind(scale);
        original.scaleYProperty().bind(scale);
        VBox.setVgrow(print, Priority.ALWAYS);

        HBox logo = Brand.mega(114);
        Group lockup = new Group(logo);
        StackPane signature = new StackPane(lockup);
        signature.setMinHeight(118);
        signature.setPrefHeight(146);
        var fit = Bindings.min(signature.widthProperty().divide(logo.widthProperty().add(1)),
                signature.heightProperty().divide(logo.heightProperty().add(1)));
        logo.scaleXProperty().bind(fit);
        logo.scaleYProperty().bind(fit);
        VBox right = new VBox(14, print, signature);
        right.setMinWidth(450);
        right.setMaxHeight(744);
        right.setAlignment(Pos.CENTER);
        if (motion) {
            TranslateTransition settle = new TranslateTransition(Duration.millis(360), logo);
            settle.setFromY(20);
            settle.setToY(0);
            settle.play();
        }
        return right;
    }

    private Button task(String title, String reference, String description, String document, String code) {
        Label name = new Label(title);
        name.getStyleClass().add("guide-name");
        Label detail = new Label(description);
        detail.getStyleClass().add("guide-copy");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        Label id = new Label(reference);
        id.getStyleClass().add("guide-id");
        HBox row = new HBox(12, new VBox(2, name, detail), space, id, Icons.of("fas-arrow-right", 14));
        row.setAlignment(Pos.CENTER_LEFT);
        Button item = new Button();
        item.setGraphic(row);
        item.setAccessibleText(title + ". " + reference + ". " + description);
        item.getStyleClass().add("guide-item");
        item.setMaxWidth(Double.MAX_VALUE);
        row.setMinWidth(0);
        row.prefWidthProperty().bind(item.widthProperty().subtract(24));
        item.setOnMouseEntered(e -> show(document, code));
        item.setOnMouseExited(e -> hide());
        item.setOnAction(e -> {
            if (!item.isHover() && !item.isFocusVisible()) show(document, code);
        });
        item.focusVisibleProperty().addListener((o, old, focused) -> {
            if (focused) show(document, code);
            else if (!item.isHover()) hide();
        });
        return item;
    }

    private void show(String document, String code) {
        preview.showDocument(document, code, UserRole.TAXPAYER, motion);
        fadeTo(1);
    }

    private void hide() {
        fadeTo(0);
    }

    private void fadeTo(double opacity) {
        reveal.stop();
        if (motion) {
            reveal.setToValue(opacity);
            reveal.playFromStart();
        } else {
            preview.setOpacity(opacity);
        }
    }

    public void setReady(boolean ready) {
        cont.setDisable(!ready);
        cont.setText(ready ? "Continue" : "Preparing workspace...");
    }
}
