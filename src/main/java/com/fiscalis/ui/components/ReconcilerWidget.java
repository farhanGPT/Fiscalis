package com.fiscalis.ui.components;

import com.fiscalis.util.Money;
import com.fiscalis.wealth.ReconciliationResult;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.math.BigDecimal;

/**
 * The signature element of Form 116: a ring that is blue when the wealth statement balances,
 * black for a small gap (up to 5% of declared inflows), red for a larger gap and grey when
 * inflows are unavailable. Shows the signed gap, a suggestion and a collapsible breakdown.
 */
public class ReconcilerWidget extends Card {

    private static final Color GREEN = Color.web("#0B2BFF");
    private static final Color AMBER = Color.web("#0D0D0F");
    private static final Color CRIMSON = Color.web("#EE2B22");
    private static final Color GREY = Color.web("#CFCBBF");

    private final Circle ring = new Circle(55);
    private final StackPane ringPane = new StackPane();
    private final Label status = new Label();
    private final Label variance = new Label();
    private final Label suggestion = new Label();
    private final VBox suggestionBox = new VBox(suggestion);
    private final HBox warningChip = new HBox(6);
    private final Label warningText = new Label();
    private final GridPane breakdown = new GridPane();
    private final GhostButton toggle = new GhostButton("Show breakdown", "fas-chevron-down");
    private final HBox actions = new HBox(8);

    public ReconcilerWidget() {
        super("Wealth reconciliation");
        getStyleClass().add("reconciler");
        ring.setFill(Color.TRANSPARENT);
        ring.setStrokeWidth(10);
        ring.setStroke(GREY);
        ringPane.getChildren().add(ring);
        ringPane.setMinSize(130, 130);
        status.getStyleClass().add("reconciler-status");
        variance.getStyleClass().add("money-huge");
        suggestionBox.getStyleClass().add("suggestion-box");
        warningChip.getStyleClass().add("warning-chip");
        warningChip.getChildren().addAll(Icons.of("fas-exclamation-triangle", 12, "icon-warning"), warningText);
        breakdown.setHgap(16);
        breakdown.setVgap(6);
        breakdown.setVisible(false);
        breakdown.setManaged(false);
        toggle.setOnAction(e -> {
            boolean show = !breakdown.isVisible();
            breakdown.setVisible(show);
            breakdown.setManaged(show);
            toggle.setText(show ? "Hide breakdown" : "Show breakdown");
        });
        actions.setAlignment(Pos.CENTER);

        VBox centre = new VBox(8, ringPane, status, variance);
        centre.setAlignment(Pos.CENTER);
        getBody().getChildren().addAll(centre, warningChip, suggestionBox, toggle, breakdown, actions);
        getBody().setAlignment(Pos.TOP_CENTER);
        showUnavailable("Waiting for figures...");
    }

    /** Extra button under the widget (e.g. "Reconcile now"). */
    public void addAction(javafx.scene.Node node) {
        actions.getChildren().add(node);
    }

    public void update(ReconciliationResult r) {
        BigDecimal v = r.getVariance();
        variance.setText(Money.formatSignedPkr(v));
        if (r.isBalanced()) {
            animate(GREEN);
            ringIcon("fas-check-circle", "icon-success");
            status.setText("Balanced");
            status.setStyle("-fx-text-fill: #0B2BFF;");
            suggestion.setText("Your wealth statement reconciles with your declared income. You can submit.");
            tint("success");
        } else {
            boolean small = isSmallGap(v, r.getInflows());
            animate(small ? AMBER : CRIMSON);
            ringIcon("fas-exclamation-triangle", small ? "icon-warning" : "icon-danger");
            status.setText("Gap detected");
            status.setStyle(small ? "-fx-text-fill: #0D0D0F;" : "-fx-text-fill: #EE2B22;");
            suggestion.setText(r.getSuggestion());
            tint(small ? "warning" : "danger");
        }
        boolean warn = r.getWarning() != null;
        warningText.setText(warn ? r.getWarning() : "");
        warningChip.setVisible(warn);
        warningChip.setManaged(warn);
        toggle.setVisible(true);
        toggle.setManaged(true);
        fillBreakdown(r);
    }

    public void showUnavailable(String message) {
        animate(GREY);
        ringIcon("fas-lock", "icon-muted");
        status.setText("Inflows unavailable");
        status.setStyle("-fx-text-fill: #5B5B63;");
        variance.setText("-");
        suggestion.setText(message);
        tint("neutral");
        warningChip.setVisible(false);
        warningChip.setManaged(false);
        toggle.setVisible(false);
        toggle.setManaged(false);
        breakdown.setVisible(false);
        breakdown.setManaged(false);
    }

    /** Amber when the gap is at most 5% of the declared inflows. */
    private static boolean isSmallGap(BigDecimal variance, BigDecimal inflows) {
        if (inflows == null || inflows.signum() == 0) {
            return false;
        }
        BigDecimal fivePercent = Money.percentOf(inflows, new BigDecimal("5"));
        return variance.abs().compareTo(fivePercent) <= 0;
    }

    private void animate(Color to) {
        ring.setStroke(to);   // colour change is immediate (no animation)
    }

    private void ringIcon(String literal, String styleClass) {
        ringPane.getChildren().setAll(ring, Icons.of(literal, 38, styleClass));
    }

    private void tint(String variant) {
        suggestionBox.getStyleClass().removeAll("suggestion-success", "suggestion-warning", "suggestion-danger",
                "suggestion-neutral");
        suggestionBox.getStyleClass().add("suggestion-" + variant);
    }

    private void fillBreakdown(ReconciliationResult r) {
        breakdown.getChildren().clear();
        int row = 0;
        row = line(row, "Change in assets", Money.formatPkr(r.getAssetChange()), false);
        row = line(row, "- Change in liabilities", Money.formatPkr(r.getLiabilityChange()), false);
        row = line(row, "- Declared inflows", Money.formatPkr(r.getInflows()), false);
        row = line(row, "+ Personal expenses", Money.formatPkr(r.getExpenses()), false);
        line(row, "Gap", Money.formatSignedPkr(r.getVariance()), true);
    }

    private int line(int row, String label, String value, boolean bold) {
        Label l = new Label(label);
        Label v = new Label(value);
        l.getStyleClass().add(bold ? "card-title" : "muted-14");
        if (bold) {
            v.setStyle("-fx-font-weight: bold;");
        }
        GridPane.setHgrow(l, Priority.ALWAYS);
        breakdown.add(l, 0, row);
        breakdown.add(v, 1, row);
        GridPane.setHalignment(v, javafx.geometry.HPos.RIGHT);
        return row + 1;
    }
}
