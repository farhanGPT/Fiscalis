package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.FlagAuditController;
import com.fiscalis.controller.view.AuditReturnView;
import com.fiscalis.controller.view.ReturnRow;
import com.fiscalis.controller.view.TaxpayerReturns;
import com.fiscalis.domain.Asset;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.AuditLog;
import com.fiscalis.domain.IncomeEntry;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.EmptyState;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SearchField;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.SummaryBar;
import com.fiscalis.ui.components.Tables;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * S10 Audit Center for FBR officers (UC11): search a taxpayer, review a submitted return read-only,
 * flag it for audit, then issue a notice (UC12, S11 dialog).
 */
public class AuditCenterScreen extends BaseScreen {

    private final FlagAuditController controller;
    private final SearchField search = new SearchField("Search by NTN or CNIC");
    private final VBox results = new VBox(16);
    private final VBox review = new VBox(16);
    private final TableView<ReturnRow> table = Tables.table();
    private String lastQuery;
    private String selectedReturnId;

    public AuditCenterScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new FlagAuditController(ctx);
        table.getColumns().add(Tables.text("Tax year", r -> "TY" + r.taxYear()));
        table.getColumns().add(Tables.node("State", r -> new StatusPill(r.stateName(), StatusPill.forState(r.stateName()))));
        table.getColumns().add(Tables.numeric("Net payable", r -> Money.format(r.netPayable())));
        table.getColumns().add(Tables.node("Warnings", this::warningChips));
        table.setPrefHeight(180);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, row) -> {
            if (row != null) {
                selectReturn(row.returnId());
            }
        });
        search.onSearch(this::search);
    }

    @Override
    public String getTitle() {
        return "Audit Center";
    }

    @Override
    public String getBreadcrumb() {
        return "Review submitted returns";
    }

    @Override
    public void onShow() {
        SectionHeader header = new SectionHeader("Audit center", "Find a taxpayer to review their submitted returns.");
        header.showWorkspace(com.fiscalis.domain.UserRole.FBR_OFFICER);
        PrimaryButton go = new PrimaryButton("Search", "fas-search");
        go.setOnAction(e -> search(search.getText()));
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox bar = new HBox(10, search, go);
        bar.setAlignment(Pos.CENTER_LEFT);
        Card lookup = new Card("Taxpayer lookup");
        lookup.getStyleClass().add("audit-lookup");
        lookup.getBody().getChildren().add(bar);
        page.getChildren().setAll(header, lookup, results, review);
        if (lastQuery == null) {
            HBox guide = new HBox(28,
                    instruction("fas-id-card", "Find a taxpayer", "Enter an NTN or CNIC, then press Enter or select Search."),
                    instruction("fas-file-alt", "Inspect a return", "Select a tax year to compare income, wealth and the asset ledger."),
                    instruction("fas-gavel", "Record a decision", "Review warnings before flagging a return or issuing a notice."));
            guide.getStyleClass().add("audit-guide");
            results.getChildren().setAll(guide);
        }
    }

    private VBox instruction(String icon, String title, String text) {
        Label heading = new Label(title, Icons.of(icon, 19, "icon-info"));
        heading.getStyleClass().add("card-title");
        heading.setGraphicTextGap(10);
        Label detail = new Label(text);
        detail.setWrapText(true);
        detail.getStyleClass().add("muted-14");
        VBox column = new VBox(10, heading, detail);
        column.setPrefWidth(300);
        HBox.setHgrow(column, Priority.ALWAYS);
        return column;
    }

    private Card card(javafx.scene.Node content) {
        Card c = new Card();
        c.getBody().getChildren().add(content);
        return c;
    }

    // ------------------------------------------------------------------ search

    private void search(String query) {
        lastQuery = query;
        review.getChildren().clear();
        loading.show();
        Async.run(() -> controller.searchTaxpayer(query), (Result<TaxpayerReturns> r) -> {
            loading.hide();
            if (r.isOk()) {
                showResults(r.getValue());
            } else if ("NOTHING_TO_AUDIT".equals(r.getCode())) {
                results.getChildren().setAll(card(new EmptyState("fas-inbox", "Nothing to audit", r.getMessage())));
            } else if ("NOT_FOUND".equals(r.getCode())) {
                results.getChildren().setAll(new Banner("fas-user-slash", r.getMessage(), Variant.WARNING));
            } else {
                results.getChildren().setAll(new Banner("fas-exclamation-circle", r.getMessage(), Variant.DANGER));
            }
        });
    }

    private void showResults(TaxpayerReturns t) {
        Label name = new Label(t.name());
        name.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label ids = new Label("NTN " + t.ntn() + "  ·  CNIC " + t.maskedCnic());
        ids.getStyleClass().add("muted-14");
        StatusPill atl = new StatusPill("ATL: " + t.atlStatus().label(),
                t.atlStatus() == AtlStatus.FILER ? Variant.SUCCESS : Variant.WARNING);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox head = new HBox(14, Icons.of("fas-user", 26, "icon-info"), new VBox(2, name, ids), spacer, atl);
        head.setAlignment(Pos.CENTER_LEFT);
        Card header = new Card();
        header.getBody().getChildren().add(head);

        Card list = new Card("Submitted returns");
        table.getItems().setAll(t.returns());
        list.getBody().getChildren().add(table);
        results.getChildren().setAll(header, list);

        ReturnRow keep = t.returns().get(0);
        for (ReturnRow row : t.returns()) {
            if (row.returnId().equals(selectedReturnId)) {
                keep = row;
            }
        }
        table.getSelectionModel().select(keep);
    }

    private HBox warningChips(ReturnRow r) {
        HBox box = new HBox(6);
        for (String w : r.warnings()) {
            Label l = new Label(w);
            HBox chip = new HBox(4, Icons.of("fas-exclamation-triangle", 10, "icon-warning"), l);
            chip.getStyleClass().add("warning-chip");
            box.getChildren().add(chip);
        }
        return box;
    }

    // ------------------------------------------------------------------ review

    private void selectReturn(String returnId) {
        selectedReturnId = returnId;
        Async.run(() -> controller.selectReturn(returnId), (Result<AuditReturnView> r) -> {
            if (r.isOk()) {
                showReview(r.getValue());
            } else {
                review.getChildren().setAll(new Banner("fas-exclamation-circle", r.getMessage(), Variant.DANGER));
            }
        });
    }

    private void showReview(AuditReturnView v) {
        TaxReturn r = v.taxReturn();
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStyleClass().add("header-only-tabs");
        tabs.getTabs().addAll(new Tab("Form 114"), new Tab("Form 116"), new Tab("Asset Ledger"));
        VBox body = new VBox(form114(v));
        tabs.getSelectionModel().selectedIndexProperty().addListener((obs, o, n) -> {
            if (n.intValue() == 0) {
                body.getChildren().setAll(form114(v));
            } else if (n.intValue() == 1) {
                body.getChildren().setAll(form116(v));
            } else {
                body.getChildren().setAll(ledger(v.statement()));
            }
        });
        Banner readOnly = new Banner("fas-eye", "Read-only for officers: TY" + r.getTaxYear() + " return of "
                + r.getOwnerName() + ", submitted " + Dates.format(r.getSubmissionDate()), Variant.INFO);
        VBox left = new VBox(12, readOnly, tabs, body);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox actions = actionPanel(v);
        actions.setPrefWidth(360);
        actions.setMinWidth(340);
        HBox row = new HBox(20, left, actions);
        review.getChildren().setAll(row);
    }

    private Card form114(AuditReturnView v) {
        Card card = new Card("Income declared (Form 114)");
        card.addTitleAction(new StatusPill(v.summary().strategyName(), Variant.INFO));
        VBox entries = new VBox(6);
        for (IncomeEntry e : v.taxReturn().getIncomeEntries()) {
            entries.getChildren().add(kv(e.getDescription(), Money.formatPkr(e.getAmount())));
        }
        card.getBody().getChildren().addAll(entries, new javafx.scene.control.Separator(), SummaryBar.breakdownGrid(v.summary()));
        return card;
    }

    private Card form116(AuditReturnView v) {
        Card card = new Card("Wealth statement (Form 116)");
        WealthStatement ws = v.statement();
        if (ws == null) {
            card.getBody().getChildren().add(new Label("No wealth statement was filed with this return."));
            return card;
        }
        card.getBody().getChildren().addAll(
                kv("Assets at start of year", Money.formatPkr(ws.getTotalAssetsPrevious())),
                kv("Assets at end of year", Money.formatPkr(ws.getTotalAssetsCurrent())),
                kv("Liabilities at start of year", Money.formatPkr(ws.getTotalLiabilitiesPrevious())),
                kv("Liabilities at end of year", Money.formatPkr(ws.getTotalLiabilitiesCurrent())),
                kv("Personal expenses", Money.formatPkr(ws.getPersonalExpenses())));
        if (v.reconciliation() != null) {
            boolean ok = v.reconciliation().isBalanced();
            card.getBody().getChildren().add(new Banner(ok ? "fas-check-circle" : "fas-exclamation-triangle",
                    ok ? "Wealth statement balances with declared income"
                            : "Unexplained wealth gap " + Money.formatSignedPkr(v.reconciliation().getVariance()),
                    ok ? Variant.SUCCESS : Variant.WARNING));
        }
        return card;
    }

    private Card ledger(WealthStatement ws) {
        Card card = new Card("Asset ledger (historical cost)");
        if (ws == null) {
            card.getBody().getChildren().add(new Label("No assets declared."));
            return card;
        }
        for (Asset a : ws.getLedger().getAssets()) {
            card.getBody().getChildren().add(kv(a.getCategory().label() + " · " + a.getDescription()
                    + " (" + Dates.format(a.getAcquisitionDate()) + ")", Money.formatPkr(a.getPurchaseValueHistorical())));
        }
        card.getBody().getChildren().add(kv("Total", Money.formatPkr(ws.getLedger().getTotal())));
        return card;
    }

    private static HBox kv(String key, String value) {
        Label k = new Label(key);
        k.getStyleClass().add("muted-14");
        Label v = new Label(value);
        v.setStyle("-fx-font-weight: 600;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new HBox(10, k, spacer, v);
    }

    // ------------------------------------------------------------------ audit action (UC11) + notice (UC12)

    private VBox actionPanel(AuditReturnView v) {
        TaxReturn r = v.taxReturn();
        Card card = new Card("Audit action");
        card.addTitleAction(new StatusPill(r.getStateName(), StatusPill.forState(r.getStateName())));
        TextArea reason = new TextArea();
        reason.setPromptText("Why is this return being selected for audit?");
        reason.setPrefRowCount(3);
        reason.setWrapText(true);
        TextField lineItem = new TextField();
        lineItem.setPromptText("e.g. Wealth statement - bank balance");
        FormRow reasonRow = new FormRow("Reason", reason);
        FormRow lineRow = new FormRow("Line item in question", lineItem);

        Button flag = new Button("Flag for Audit");
        flag.getStyleClass().add("btn-warning");
        flag.setGraphic(Icons.of("fas-flag", 14));
        flag.setMaxWidth(Double.MAX_VALUE);
        boolean submitted = r.getStateName().equals("Submitted");
        flag.setDisable(!submitted);

        PrimaryButton issue = new PrimaryButton("Issue Notice", "fas-gavel");
        issue.setMaxWidth(Double.MAX_VALUE);
        issue.setDisable(!r.getStateName().equals("Under Audit"));
        issue.setOnAction(e -> new IssueNoticeDialog(ctx, r, () -> {
            shell.refreshIdentity();
            search(lastQuery);
        }).open());

        VBox messages = new VBox(8);
        if (!submitted) {
            messages.getChildren().add(new Banner("fas-info-circle", "This return is " + r.getStateName()
                    + (r.getStateName().equals("Under Audit") ? ". You can now issue a notice." : "."), Variant.INFO));
        }
        flag.setOnAction(e -> {
            reasonRow.clearError();
            String why = reason.getText();
            String item = lineItem.getText();
            flag.setDisable(true);
            Async.run(() -> controller.flagForAudit(r.getReturnId(), why, item), (Result<AuditLog> res) -> {
                flag.setDisable(false);
                if (res.isOk()) {
                    Toast.show("Return flagged: now Under Audit", Variant.WARNING);
                    search(lastQuery);
                } else if ("REASON_REQUIRED".equals(res.getCode())) {
                    reasonRow.setError("Enter the reason for the audit");
                } else if ("WRONG_STATE".equals(res.getCode())) {
                    messages.getChildren().setAll(new Banner("fas-info-circle", res.getMessage(), Variant.INFO));
                } else {
                    Toast.show(res.getMessage(), Variant.DANGER);
                }
            });
        });
        card.getBody().getChildren().addAll(messages, reasonRow, lineRow, flag, issue);

        Card history = new Card("Previous flags");
        List<AuditLog> logs = v.auditLogEntries();
        if (logs.isEmpty()) {
            Label none = new Label("No flags yet.");
            none.getStyleClass().add("muted-14");
            history.getBody().getChildren().add(none);
        }
        for (AuditLog log : logs) {
            Label when = new Label(Dates.format(log.getLoggedAt()));
            when.getStyleClass().add("muted");
            Label why = new Label(log.getReason() + (log.getLineItem() == null ? "" : "  (" + log.getLineItem() + ")"));
            why.setWrapText(true);
            history.getBody().getChildren().add(new VBox(2, when, why));
        }
        GridPane.setHgrow(card, Priority.ALWAYS);
        return new VBox(16, card, history);
    }
}
