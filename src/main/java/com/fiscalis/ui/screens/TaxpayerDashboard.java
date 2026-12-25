package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.DashboardService;
import com.fiscalis.controller.view.DashboardView;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.ButtonMotion;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.EmptyState;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatCard;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Navigator;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.util.Map;

/** S2 Taxpayer dashboard: status tiles, income chart and a "next steps" checklist. Each filing step opens its related screen. */
public class TaxpayerDashboard extends BaseScreen {

    public TaxpayerDashboard(AppContext ctx, AppShell shell) {
        super(ctx, shell);
    }

    @Override
    public String getTitle() {
        return "Dashboard";
    }

    @Override
    public String getBreadcrumb() {
        return "Overview of tax year " + year();
    }

    @Override
    public void onShow() {
        loading.show();
        DashboardService service = new DashboardService(ctx);
        int y = year();
        Async.run(() -> service.load(y), (Result<DashboardView> r) -> {
            loading.hide();
            if (r.isOk()) {
                render(r.getValue());
            } else {
                page.getChildren().setAll(new Banner("fas-exclamation-circle", r.getMessage(), Variant.DANGER));
            }
        });
    }

    private void render(DashboardView v) {
        page.getChildren().clear();
        SectionHeader header = new SectionHeader("Hello, " + v.firstName(), "Tax year " + v.taxYear() + "   /   Personal filing");
        header.showWorkspace(com.fiscalis.domain.UserRole.TAXPAYER);
        page.getChildren().add(header);

        if (!v.submitted() && v.filingDeadline() != null && v.daysToDeadline() <= 30) {
            int days = v.daysToDeadline();
            String message = days < 0
                    ? "Your tax filing deadline passed " + (-days) + " days ago. Review your return and outstanding steps."
                    : days == 0 ? "Your tax filing deadline is today. Review your return and outstanding steps."
                    : "Your tax filing deadline is in " + days + " days. Review your return and outstanding steps.";
            page.getChildren().add(new Banner("fas-calendar-alt", message,
                    days < 0 ? Variant.DANGER : Variant.WARNING));
        }

        if (!v.hasNtn()) {
            Banner b = new Banner("fas-id-card", "You need an NTN before you can file a return.", Variant.WARNING);
            PrimaryButton reg = new PrimaryButton("Register NTN");
            reg.setOnAction(e -> shell.navigate(Navigator.REGISTER_NTN));
            b.addAction(reg);
            page.getChildren().add(b);
            return;
        }

        page.getChildren().add(filingProgress(v));
        page.getChildren().add(statRow(v));
        page.getChildren().add(quickAccess());

        HBox lower = new HBox(20, incomeCard(v), nextStepsCard(v));
        HBox.setHgrow(lower.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(lower.getChildren().get(1), Priority.ALWAYS);
        page.getChildren().add(lower);
        animateDashboard();
    }

    private Card filingProgress(DashboardView v) {
        Card card = new Card();
        card.getStyleClass().add("dashboard-card");

        boolean returnReady = v.form114Saved();
        boolean wealthReady = v.form116Saved() && "BALANCED".equals(v.wealthStatus());
        boolean paymentDone = v.paid() || (v.submitted() && v.netPayable() != null
                && v.netPayable().signum() <= 0);
        boolean[] steps = {returnReady, wealthReady, v.submitted(), paymentDone};
        int complete = 0;
        for (boolean step : steps) if (step) complete++;

        Label count = new Label("Filing progress     " + complete + " of 4");
        count.getStyleClass().add("dashboard-progress-count");
        ProgressBar progress = new ProgressBar(0);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("dashboard-progress");
        Timeline fill = new Timeline(new KeyFrame(Duration.millis(240),
                new KeyValue(progress.progressProperty(), complete / 4.0, Interpolator.EASE_OUT)));
        if (Boolean.getBoolean("fiscalis.reduceMotion")) progress.setProgress(complete / 4.0);
        else fill.play();

        String[] labels = {"Return", "Wealth", "Submit", "Payment"};
        String[] destinations = {Navigator.FORM_114, Navigator.FORM_116, Navigator.SUBMIT, Navigator.PSID};
        HBox stages = new HBox(10);
        for (int i = 0; i < steps.length; i++) {
            Label mark = new Label(steps[i] ? "✓" : String.format("%02d", i + 1));
            mark.getStyleClass().addAll("dashboard-stage-mark", steps[i] ? "stage-done" : "stage-pending");
            Button stage = new Button(labels[i], mark);
            stage.getStyleClass().add("filing-step");
            stage.setMaxWidth(Double.MAX_VALUE);
            stage.setAccessibleText(labels[i] + (steps[i] ? ", complete" : ", pending"));
            String destination = destinations[i];
            stage.setOnAction(e -> shell.navigate(destination));
            HBox.setHgrow(stage, Priority.ALWAYS);
            stages.getChildren().add(stage);
        }

        String nextScreen = !returnReady ? Navigator.FORM_114
                : !wealthReady ? Navigator.FORM_116
                : !v.submitted() ? Navigator.SUBMIT : Navigator.PSID;
        String nextLabel = !returnReady ? "Continue to Form 114"
                : !wealthReady ? "Balance wealth statement"
                : !v.submitted() ? "Review and submit return"
                : !paymentDone ? "Open PSID payments" : "View payment details";
        PrimaryButton next = new PrimaryButton(nextLabel, "fas-arrow-right");
        next.setOnAction(e -> shell.navigate(nextScreen));

        HBox top = new HBox(12, count, new Region(), next);
        top.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(top.getChildren().get(1), Priority.ALWAYS);
        card.getStyleClass().add("filing-track");
        card.getBody().getChildren().addAll(top, progress, stages);
        return card;
    }

    private Card quickAccess() {
        Card card = new Card("Tax workspace");
        card.getStyleClass().add("dashboard-card");
        HBox actions = new HBox(12,
                quickAction("fas-file-invoice-dollar", "Income & tax return", Navigator.FORM_114),
                quickAction("fas-balance-scale", "Wealth & assets", Navigator.FORM_116),
                quickAction("fas-receipt", "Payments & receipts", Navigator.PSID));
        for (Node action : actions.getChildren()) HBox.setHgrow(action, Priority.ALWAYS);
        card.getBody().getChildren().add(actions);
        return card;
    }

    private Button quickAction(String icon, String label, String screen) {
        Button button = new Button(label, Icons.of(icon, 17, "icon-info"));
        button.getStyleClass().add("dashboard-action");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(e -> shell.navigate(screen));
        ButtonMotion.attach(button);
        return button;
    }

    private void animateDashboard() {
        if (Boolean.getBoolean("fiscalis.reduceMotion")) return;
        long delay = 0;
        for (Node section : page.getChildren()) {
            animateIn(section, delay);
            delay += 32;
        }
    }

    private void animateIn(Node node, long delayMillis) {
        node.setOpacity(0);
        node.setTranslateY(9);
        PauseTransition pause = new PauseTransition(Duration.millis(delayMillis));
        pause.setOnFinished(e -> {
            FadeTransition fade = new FadeTransition(Duration.millis(210), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);
            TranslateTransition settle = new TranslateTransition(Duration.millis(230), node);
            settle.setFromY(9);
            settle.setToY(0);
            settle.setInterpolator(Interpolator.EASE_OUT);
            new ParallelTransition(fade, settle).play();
        });
        pause.play();
    }

    private GridPane statRow(DashboardView v) {
        StatCard status = new StatCard("fas-file-alt", "RETURN STATUS", Variant.INFO);
        status.getStyleClass().add("dashboard-stat");
        String state = v.stateName() == null ? "Not started" : v.stateName();
        status.setValueNode(new StatusPill(state, StatusPill.forState(v.stateName())));
        status.setCaption(v.atlStatus() == AtlStatus.FILER ? "You are on the Active Taxpayer List" : "Not on the ATL yet (Non-Filer)");

        StatCard net = new StatCard("fas-wallet", "NET PAYABLE", Variant.SUCCESS);
        net.getStyleClass().add("dashboard-stat");
        BigDecimal amount = v.netPayable();
        if (amount == null) {
            net.setValue("-");
            net.setCaption("Fill Form 114 to see your tax");
        } else if (amount.signum() < 0) {
            net.setValue(Money.formatPkr(amount.negate()));
            net.setCaption("Refundable");
            net.setVariant(Variant.INFO);
        } else {
            net.setValue(Money.formatPkr(amount));
            net.setCaption(v.paid() ? "Paid - CPR issued" : "Payable");
        }

        StatCard wealth = new StatCard("fas-balance-scale", "WEALTH STATEMENT", Variant.NEUTRAL);
        wealth.getStyleClass().add("dashboard-stat");
        if ("BALANCED".equals(v.wealthStatus())) {
            wealth.setValue("Balanced");
            wealth.setVariant(Variant.SUCCESS);
            wealth.setCaption("Variance PKR 0");
        } else if ("GAP".equals(v.wealthStatus())) {
            wealth.setValue("Gap");
            wealth.setVariant(Variant.DANGER);
            wealth.setCaption("Variance " + Money.formatSignedPkr(v.variance()));
        } else {
            wealth.setValue("Not started");
        }

        StatCard deadline = new StatCard("fas-calendar-alt", "FILING DEADLINE", Variant.WARNING);
        deadline.getStyleClass().add("dashboard-stat");
        if (v.filingDeadline() == null) {
            deadline.setValue("-");
        } else {
            deadline.setValue(Dates.format(v.filingDeadline()));
            int d = v.daysToDeadline();
            deadline.setCaption(d >= 0 ? d + " days left" : (-d) + " days overdue");
            deadline.setVariant(d >= 0 ? Variant.INFO : Variant.DANGER);
        }

        GridPane grid = new GridPane();
        grid.setHgap(0);
        grid.getStyleClass().add("ledger-stats");
        StatCard[] cards = {status, net, wealth, deadline};
        for (int i = 0; i < cards.length; i++) {
            javafx.scene.layout.ColumnConstraints cc = new javafx.scene.layout.ColumnConstraints();
            cc.setPercentWidth(25);
            grid.getColumnConstraints().add(cc);
            grid.add(cards[i], i, 0);
        }
        return grid;
    }

    private Card incomeCard(DashboardView v) {
        Card card = new Card("Income by source");
        card.getStyleClass().add("dashboard-card");
        if (v.incomeBySource().isEmpty()) {
            Label empty = new Label(v.form114Saved() ? "No income entries yet." : "Your income summary will appear here once you start Form 114.");
            empty.setWrapText(true);
            empty.getStyleClass().add("dashboard-empty-copy");
            card.getBody().getChildren().add(empty);
            return card;
        }
        PieChart chart = new PieChart();
        for (Map.Entry<String, BigDecimal> e : v.incomeBySource().entrySet()) {
            // PieChart needs a double; this is display-only, money stays BigDecimal everywhere else
            chart.getData().add(new PieChart.Data(e.getKey() + "  " + Money.format(e.getValue()), e.getValue().doubleValue()));
        }
        chart.setLegendVisible(true);
        chart.setLabelsVisible(false);
        chart.setPrefHeight(260);
        card.getBody().getChildren().add(chart);
        return card;
    }

    private Card nextStepsCard(DashboardView v) {
        Card card = new Card("Filing checklist");
        card.getStyleClass().add("dashboard-card");
        boolean payable = v.netPayable() != null && v.netPayable().signum() > 0;
        card.getBody().getChildren().addAll(
                step("File Form 114", v.form114Saved(), Navigator.FORM_114),
                step("Prepare Form 116 (wealth statement)", v.form116Saved() && "BALANCED".equals(v.wealthStatus()), Navigator.FORM_116),
                step("Submit return", v.submitted(), Navigator.SUBMIT),
                step(payable ? "Pay tax (PSID)" : "Pay tax (nothing due)", v.paid() || (v.submitted() && !payable), Navigator.PSID));
        return card;
    }

    private HBox step(String text, boolean done, String screen) {
        Label l = new Label(text);
        l.getStyleClass().add(done ? "done-text" : "todo-text");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        GhostButton go = new GhostButton(done ? "View" : "Go", "fas-arrow-right");
        go.setOnAction(e -> shell.navigate(screen));
        HBox row = new HBox(10, Icons.of(done ? "fas-check-circle" : "far-circle", 18, done ? "icon-success" : "icon-muted"),
                l, spacer, go);
        row.getStyleClass().add("check-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
