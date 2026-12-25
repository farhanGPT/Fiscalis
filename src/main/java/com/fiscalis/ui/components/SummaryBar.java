package com.fiscalis.ui.components;

import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.TaxLine;
import com.fiscalis.util.Money;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Sticky bar at the bottom of Form 114: gross, deductions, strategy, tax, withholding and net payable.
 * Updated on every change; "View breakdown" lists each TaxLine (base, surcharges, penalty, credits).
 */
public class SummaryBar extends HBox {

    private final Label gross = value();
    private final Label deductions = value();
    private final StatusPill strategy = new StatusPill("-", Variant.INFO);
    private final Label tax = value();
    private final Label withholding = value();
    private final Label netLabel = new Label("NET PAYABLE");
    private final Label net = new Label("-");
    private final HBox actions = new HBox(10);
    private ReturnSummary last;

    public SummaryBar() {
        getStyleClass().add("summary-bar");
        net.getStyleClass().add("summary-net");
        netLabel.getStyleClass().add("summary-label");
        GhostButton breakdown = new GhostButton("View breakdown", "fas-list");
        breakdown.setOnAction(e -> showBreakdown());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        actions.setAlignment(Pos.CENTER_RIGHT);
        getChildren().addAll(item("GROSS INCOME", gross), item("DEDUCTIONS", deductions), item("STRATEGY", strategy),
                item("TAX LIABILITY", tax), item("WITHHOLDING", withholding), new VBox(2, netLabel, net),
                breakdown, spacer, actions);
    }

    private static Label value() {
        Label l = new Label("-");
        l.getStyleClass().add("summary-value");
        return l;
    }

    private static VBox item(String label, Node value) {
        Label l = new Label(label);
        l.getStyleClass().add("summary-label");
        VBox box = new VBox(2, l, value);
        box.getStyleClass().add("summary-item");
        return box;
    }

    public void addAction(Node node) {
        actions.getChildren().add(node);
    }

    public void update(ReturnSummary s) {
        last = s;
        gross.setText(Money.format(s.grossIncome()));
        deductions.setText(Money.format(s.deductions()));
        strategy.setText(s.strategyName());
        tax.setText(Money.format(s.calculatedTaxLiability()));
        withholding.setText(Money.format(s.withholdingTaxPaid()));
        if (s.refundable()) {
            netLabel.setText("REFUNDABLE");
            net.setText(Money.formatPkr(s.netPayable().negate()));
            net.getStyleClass().remove("net-payable");
            if (!net.getStyleClass().contains("net-refund")) {
                net.getStyleClass().add("net-refund");
            }
        } else {
            netLabel.setText("NET PAYABLE");
            net.setText(Money.formatPkr(s.netPayable()));
            net.getStyleClass().remove("net-refund");
            if (!net.getStyleClass().contains("net-payable")) {
                net.getStyleClass().add("net-payable");
            }
        }
    }

    private void showBreakdown() {
        if (last == null) {
            return;
        }
        Label title = new Label("Tax breakdown");
        title.getStyleClass().add("modal-title");
        Modal.show(new VBox(14, title, breakdownGrid(last), closeRow()), 520, null);
    }

    private static HBox closeRow() {
        SecondaryButton close = new SecondaryButton("Close");
        close.setOnAction(e -> Modal.close());
        HBox row = new HBox(close);
        row.setAlignment(Pos.CENTER_RIGHT);
        return row;
    }

    /** Line-by-line table used here and on the review / submit screens. */
    public static GridPane breakdownGrid(ReturnSummary s) {
        GridPane g = new GridPane();
        g.setHgap(24);
        g.setVgap(10);
        int row = 0;
        row = add(g, row, "Gross income", Money.formatPkr(s.grossIncome()), false);
        row = add(g, row, "Deductions", Money.formatPkr(s.deductions()), false);
        row = add(g, row, "Taxable income", Money.formatPkr(s.taxableIncome()), true);
        for (TaxLine line : s.lines()) {
            row = add(g, row, line.label(), Money.formatPkr(line.amount()), false);
        }
        row = add(g, row, "Tax liability", Money.formatPkr(s.calculatedTaxLiability()), true);
        row = add(g, row, "Less: tax withheld", "-" + Money.formatPkr(s.withholdingTaxPaid()), false);
        if (s.refundable()) {
            add(g, row, "Refundable", Money.formatPkr(s.netPayable().negate()), true);
        } else {
            add(g, row, "Net payable", Money.formatPkr(s.netPayable()), true);
        }
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c2.setHalignment(javafx.geometry.HPos.RIGHT);
        g.getColumnConstraints().addAll(c1, c2);
        return g;
    }

    private static int add(GridPane g, int row, String label, String value, boolean bold) {
        Label l = new Label(label);
        Label v = new Label(value);
        if (bold) {
            l.setStyle("-fx-font-weight: bold;");
            v.setStyle("-fx-font-weight: bold;");
        } else {
            l.getStyleClass().add("muted-14");
        }
        g.add(l, 0, row);
        g.add(v, 1, row);
        return row + 1;
    }
}
