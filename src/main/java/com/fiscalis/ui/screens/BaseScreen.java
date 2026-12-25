package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.ui.components.LoadingOverlay;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Screen;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Common layout of a shell screen: a scrollable padded column with a loading overlay on top. */
public abstract class BaseScreen implements Screen {

    protected final AppContext ctx;
    protected final AppShell shell;
    protected final VBox page = new VBox();
    protected final LoadingOverlay loading = new LoadingOverlay();
    private final StackPane root;

    protected BaseScreen(AppContext ctx, AppShell shell) {
        this.ctx = ctx;
        this.shell = shell;
        page.getStyleClass().add("content-pane");
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        root = new StackPane(scroll, loading);
    }

    @Override
    public Node getView() {
        return root;
    }

    /** Lets a screen put something under the scroll area (e.g. the Form 114 summary bar). */
    protected StackPane getRoot() {
        return root;
    }

    /** Replaces the page with a full-width message card for errors that stop the whole screen. */
    protected void showBlocking(String icon, String title, String message, javafx.scene.control.Button action) {
        com.fiscalis.ui.components.Card card = new com.fiscalis.ui.components.Card();
        card.getBody().getChildren().add(new com.fiscalis.ui.components.EmptyState(icon, title, message, action));
        page.getChildren().setAll(card);
    }

    /** Standard handling of a failed load: client not chosen, forbidden, database error. */
    protected void showLoadError(com.fiscalis.util.Result<?> r) {
        if ("NO_CLIENT_SELECTED".equals(r.getCode())) {
            com.fiscalis.ui.components.PrimaryButton go = new com.fiscalis.ui.components.PrimaryButton("Open Firm Dashboard");
            go.setOnAction(e -> shell.navigate(com.fiscalis.ui.shell.Navigator.CLIENTS));
            showBlocking("fas-users", "Choose a client first", r.getMessage(), go);
        } else if ("DB_ERROR".equals(r.getCode())) {
            com.fiscalis.ui.components.PrimaryButton retry = new com.fiscalis.ui.components.PrimaryButton("Retry", "fas-redo");
            retry.setOnAction(e -> onShow());
            showBlocking("fas-database", "Database unavailable", r.getMessage(), retry);
        } else {
            showBlocking("fas-exclamation-circle", "Not available", r.getMessage(), null);
        }
    }

    protected int year() {
        return ctx.getSelectedTaxYear();
    }
}
