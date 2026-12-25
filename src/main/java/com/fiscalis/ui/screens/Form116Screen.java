package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.AssetLedgerController;
import com.fiscalis.controller.ReconciliationController;
import com.fiscalis.controller.WealthStatementController;
import com.fiscalis.controller.view.LedgerView;
import com.fiscalis.controller.view.WealthInput;
import com.fiscalis.controller.view.WealthView;
import com.fiscalis.domain.Asset;
import com.fiscalis.domain.AssetCategory;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.ConfirmDialog;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Modal;
import com.fiscalis.ui.components.MoneyField;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.ReconcilerWidget;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Navigator;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;
import javafx.geometry.Pos;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * S5 Form 116 wealth statement (UC5) with the Asset Ledger tab (UC4) and the ReconcilerWidget (UC6).
 * Every figure change is reconciled and saved at once, so the widget is always up to date.
 */
public class Form116Screen extends BaseScreen {

    private final WealthStatementController wealthController;
    private final ReconciliationController reconcileController;
    private final AssetLedgerController ledgerController;
    private final ReconcilerWidget widget = new ReconcilerWidget();
    private final TabPane tabs = new TabPane();
    private final VBox statementTab = new VBox(16);
    private final VBox ledgerTab = new VBox(16);
    private final VBox tabBody = new VBox();
    private final MoneyField prevAssets = new MoneyField();
    private final MoneyField prevLiabilities = new MoneyField();
    private final MoneyField liabilities = new MoneyField();
    private final MoneyField expenses = new MoneyField();
    private final Label totalAssets = new Label();
    private WealthView view;
    private boolean editable;

    public Form116Screen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        wealthController = new WealthStatementController(ctx);
        reconcileController = new ReconciliationController(ctx);
        ledgerController = new AssetLedgerController(ctx);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        // The TabPane shows only the headers; the active content sits in a normal VBox below it,
        // so a long ledger grows the page instead of being clipped to the first tab's height.
        tabs.getTabs().addAll(new Tab("Statement"), new Tab("Asset Ledger"));
        tabs.getStyleClass().add("header-only-tabs");
        tabs.getSelectionModel().selectedIndexProperty().addListener((obs, o, n) -> {
            tabBody.getChildren().setAll(n.intValue() == 0 ? statementTab : ledgerTab);
            tabBody.setOpacity(0);
            tabBody.setTranslateY(5);
            FadeTransition fade = new FadeTransition(Duration.millis(180), tabBody);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);
            TranslateTransition settle = new TranslateTransition(Duration.millis(190), tabBody);
            settle.setFromY(5);
            settle.setToY(0);
            settle.setInterpolator(Interpolator.EASE_OUT);
            new ParallelTransition(fade, settle).play();
        });
        tabBody.getChildren().setAll(statementTab);
        GhostButton reconcileNow = new GhostButton("Reconcile now", "fas-sync");
        reconcileNow.setOnAction(e -> reconcileNow());
        widget.addAction(reconcileNow);
        totalAssets.getStyleClass().add("money-big");
    }

    @Override
    public String getTitle() {
        return "Form 116 Wealth";
    }

    @Override
    public String getBreadcrumb() {
        return "Wealth statement · TY" + year();
    }

    @Override
    public void onShow() {
        loading.show();
        int y = year();
        Async.run(() -> wealthController.openWealthStatement(y), (Result<WealthView> r) -> {
            loading.hide();
            if (r.isOk()) {
                view = r.getValue();
                editable = view.editable();
                render();
                reconcileNow();
                loadLedger();
            } else if ("NO_DRAFT_114".equals(r.getCode())) {
                PrimaryButton start = new PrimaryButton("Start Form 114", "fas-file-invoice-dollar");
                start.setOnAction(e -> shell.navigate(Navigator.FORM_114));
                showBlocking("fas-balance-scale", "Start Form 114 first",
                        "The wealth statement checks your assets against the income you declare in Form 114.", start);
            } else {
                showLoadError(r);
            }
        });
    }

    // ------------------------------------------------------------------ layout

    private void render() {
        SectionHeader header = new SectionHeader("Form 116 — Wealth statement TY" + view.taxYear(),
                "Assets at historical cost, liabilities and personal expenses. The reconciler checks they explain your income.");
        PrimaryButton save = new PrimaryButton("Save Draft", "fas-save");
        save.setDisable(!editable);
        save.setOnAction(e -> saveDraft(save));
        header.addAction(save);
        page.getChildren().setAll(header);
        if (!editable) {
            page.getChildren().add(new Banner("fas-lock", "This return is locked for editing (already submitted).", Variant.INFO));
        }
        buildStatementTab();
        VBox left = new VBox(12, tabs, tabBody);
        HBox.setHgrow(left, Priority.ALWAYS);
        widget.setMaxHeight(Region.USE_PREF_SIZE);
        HBox body = new HBox(20, left, widget);
        body.setAlignment(Pos.TOP_LEFT);
        page.getChildren().add(body);
        if (view.reconciliation() != null) {
            widget.update(view.reconciliation());
        }
    }

    private void buildStatementTab() {
        WealthStatement ws = view.statement();
        boolean openingEditable = editable && view.firstTimeFiler();

        Card previous = new Card("Previous year (opening balances)");
        if (!view.firstTimeFiler()) {
            previous.addTitleAction(new StatusPill("Carried forward from TY" + (view.taxYear() - 1), Variant.INFO));
        }
        prevAssets.setAmount(ws.getTotalAssetsPrevious());
        prevLiabilities.setAmount(ws.getTotalLiabilitiesPrevious());
        prevAssets.setDisable(!openingEditable);
        prevLiabilities.setDisable(!openingEditable);
        FormRow pa = new FormRow("Total assets at the start of the year", prevAssets);
        FormRow pl = new FormRow("Total liabilities at the start of the year", prevLiabilities);
        prevAssets.bindRow(pa);
        prevLiabilities.bindRow(pl);
        previous.getBody().getChildren().add(twoColumns(pa, pl));
        if (view.firstTimeFiler()) {
            Label note = new Label("First return with Fiscalis: type the figures from your last wealth statement.");
            note.getStyleClass().add("field-help");
            previous.getBody().getChildren().add(note);
        }

        Card current = new Card("Current year");
        totalAssets.setText(Money.formatPkr(view.ledgerTotal()));
        GhostButton editLedger = new GhostButton("Edit in Asset Ledger", "fas-edit");
        editLedger.setOnAction(e -> tabs.getSelectionModel().select(1));
        VBox assetsBox = new VBox(4, fieldLabel("Total assets (from the ledger)"), totalAssets, editLedger);
        liabilities.setAmount(ws.getTotalLiabilitiesCurrent());
        expenses.setAmount(ws.getPersonalExpenses());
        liabilities.setDisable(!editable);
        expenses.setDisable(!editable);
        FormRow lr = new FormRow("Current liabilities", liabilities, "Loans and amounts you owe at 30 June");
        FormRow er = new FormRow("Annual personal expenses", expenses, "Household, education, travel, utilities...");
        liabilities.bindRow(lr);
        expenses.bindRow(er);
        current.getBody().getChildren().addAll(assetsBox, twoColumns(lr, er));

        Card inflows = new Card("Declared inflows (from Form 114)");
        Label inflowValue = new Label(Money.formatPkr(view.declaredInflows()));
        inflowValue.getStyleClass().add("money-big");
        Label inflowHelp = new Label("Gross income from your saved Form 114. Change it there.");
        inflowHelp.getStyleClass().add("field-help");
        inflows.getBody().getChildren().addAll(inflowValue, inflowHelp);

        statementTab.getChildren().setAll(previous, current, inflows);

        prevAssets.onAmountChanged(v -> updateFigure(ReconciliationController.PREV_ASSETS, v));
        prevLiabilities.onAmountChanged(v -> updateFigure(ReconciliationController.PREV_LIABILITIES, v));
        liabilities.onAmountChanged(v -> updateFigure(ReconciliationController.LIABILITIES, v));
        expenses.onAmountChanged(v -> updateFigure(ReconciliationController.EXPENSES, v));
    }

    private static Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private static GridPane twoColumns(javafx.scene.Node a, javafx.scene.Node b) {
        GridPane g = new GridPane();
        g.setHgap(24);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        g.getColumnConstraints().addAll(half, half);
        g.add(a, 0, 0);
        g.add(b, 1, 0);
        return g;
    }

    // ------------------------------------------------------------------ reconcile (UC6)

    private void reconcileNow() {
        String id = view.returnId();
        Async.run(() -> reconcileController.reconcile(id), this::showReconciliation);
    }

    private void updateFigure(String field, BigDecimal value) {
        BigDecimal v = value == null ? BigDecimal.ZERO : value;
        Async.run(() -> reconcileController.updateFigure(field, v), this::showReconciliation);
    }

    private void showReconciliation(Result<ReconciliationResult> r) {
        if (r.isOk()) {
            widget.update(r.getValue());
        } else if ("INFLOWS_UNAVAILABLE".equals(r.getCode())) {
            widget.showUnavailable(r.getMessage());
        } else if (!"NOT_EDITABLE".equals(r.getCode())) {
            Toast.show(r.getMessage(), Variant.DANGER);
        }
    }

    private void saveDraft(PrimaryButton save) {
        WealthInput input = new WealthInput(prevAssets.getAmount(), prevLiabilities.getAmount(),
                orZero(liabilities.getAmount()), orZero(expenses.getAmount()));
        save.setLoading(true);
        Async.run(() -> {
            Result<WealthView> entered = wealthController.enterWealthDetails(input);
            if (!entered.isOk()) {
                return entered;
            }
            return wealthController.saveDraft();
        }, (Result<WealthView> r) -> {
            save.setLoading(false);
            if (!r.isOk()) {
                Toast.show(r.getMessage(), Variant.DANGER);
                return;
            }
            if (r.getValue().statement().isBalanced()) {
                Toast.show("Wealth statement saved and balanced", Variant.SUCCESS);
            } else {
                Toast.show("Saved as unbalanced; Submit Return stays blocked until it balances", Variant.WARNING);
            }
            if (r.getValue().reconciliation() != null) {
                widget.update(r.getValue().reconciliation());
            }
        });
    }

    private static BigDecimal orZero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    // ------------------------------------------------------------------ asset ledger (UC4)

    private void loadLedger() {
        String id = view.returnId();
        Async.run(() -> ledgerController.openAssetLedger(id), this::showLedger);
    }

    private void showLedger(Result<LedgerView> r) {
        if (!r.isOk()) {
            ledgerTab.getChildren().setAll(new Banner("fas-exclamation-circle", r.getMessage(), Variant.DANGER));
            return;
        }
        LedgerView lv = r.getValue();
        totalAssets.setText(Money.formatPkr(lv.total()));
        if (lv.reconciliation() != null) {
            widget.update(lv.reconciliation());
        }

        Label grand = new Label(Money.formatPkr(lv.total()));
        grand.getStyleClass().add("money-huge");
        PrimaryButton add = new PrimaryButton("Add Asset", "fas-plus");
        add.setDisable(!lv.editable());
        add.setOnAction(e -> openAssetDialog(null));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, new VBox(2, fieldLabel("Total assets at historical cost"), grand), spacer, add);
        top.setAlignment(Pos.CENTER_LEFT);
        Card summary = new Card();
        summary.getBody().getChildren().add(top);
        ledgerTab.getChildren().setAll(summary);

        for (Map.Entry<AssetCategory, List<Asset>> group : lv.assetsByCategory().entrySet()) {
            ledgerTab.getChildren().add(categoryCard(group.getKey(), group.getValue(), lv.editable()));
        }
    }

    private Card categoryCard(AssetCategory category, List<Asset> assets, boolean canEdit) {
        Card card = new Card(category.label());
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Asset a : assets) {
            subtotal = subtotal.add(a.getPurchaseValueHistorical());
        }
        Label sub = new Label(Money.formatPkr(subtotal));
        sub.setStyle("-fx-font-weight: bold;");
        card.addTitleAction(sub);
        if (assets.isEmpty()) {
            Label none = new Label("No " + category.label().toLowerCase() + " recorded.");
            none.getStyleClass().add("muted-14");
            card.getBody().getChildren().add(none);
            return card;
        }
        for (Asset a : assets) {
            card.getBody().getChildren().add(assetRow(a, canEdit));
        }
        return card;
    }

    private HBox assetRow(Asset a, boolean canEdit) {
        Label desc = new Label(a.getDescription());
        desc.setStyle("-fx-font-weight: 600;");
        Label date = new Label("Acquired " + Dates.format(a.getAcquisitionDate()));
        date.getStyleClass().add("muted");
        VBox left = new VBox(2, desc, date);
        HBox.setHgrow(left, Priority.ALWAYS);
        Label cost = new Label(Money.format(a.getPurchaseValueHistorical()));
        cost.getStyleClass().add("money");
        cost.setMinWidth(130);
        cost.setAlignment(Pos.CENTER_RIGHT);
        GhostButton edit = new GhostButton("", "fas-edit").muted();
        edit.setTooltip(new Tooltip("Edit"));
        edit.setOnAction(e -> openAssetDialog(a));
        GhostButton delete = new GhostButton("", "fas-trash").danger();
        delete.setTooltip(new Tooltip("Delete"));
        delete.setOnAction(e -> ConfirmDialog.ask("Delete asset?", "Remove \"" + a.getDescription()
                + "\" from the ledger? The reconciliation is recalculated.", "Delete", true,
                () -> Async.run(() -> ledgerController.deleteAsset(a.getAssetId()), this::afterLedgerChange)));
        edit.setDisable(!canEdit);
        delete.setDisable(!canEdit);
        HBox row = new HBox(10, left, cost, edit, delete);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("row-divider");
        return row;
    }

    /** Add (existing == null) or edit dialog. Category and description are fixed when editing. */
    private void openAssetDialog(Asset existing) {
        Label title = new Label(existing == null ? "Add asset" : "Edit asset");
        title.getStyleClass().add("modal-title");
        ComboBox<AssetCategory> category = new ComboBox<>();
        category.getItems().setAll(AssetCategory.values());
        category.setMaxWidth(Double.MAX_VALUE);
        TextField description = new TextField();
        description.setPromptText("e.g. Honda Civic 2020");
        MoneyField value = new MoneyField();
        DatePicker date = new DatePicker();
        date.setMaxWidth(Double.MAX_VALUE);
        date.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(empty || item.isAfter(Dates.today()));
            }
        });
        if (existing == null) {
            category.setValue(ledgerController.getSelectedCategory() == null ? AssetCategory.PROPERTY
                    : ledgerController.getSelectedCategory());
        } else {
            category.setValue(existing.getCategory());
            description.setText(existing.getDescription());
            value.setAmount(existing.getPurchaseValueHistorical());
            date.setValue(existing.getAcquisitionDate());
            category.setDisable(true);
            description.setDisable(true);
        }
        category.valueProperty().addListener((o, a, b) -> ledgerController.selectCategory(b));

        FormRow catRow = new FormRow("Category", category);
        FormRow descRow = new FormRow("Description", description);
        FormRow valueRow = new FormRow("Historical purchase value", value, "Enter what you actually paid — no revaluation");
        value.bindRow(valueRow);
        FormRow dateRow = new FormRow("Acquisition date", date);

        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> Modal.close());
        PrimaryButton save = new PrimaryButton(existing == null ? "Add asset" : "Save changes");
        save.setOnAction(e -> {
            descRow.clearError();
            valueRow.clearError();
            dateRow.clearError();
            AssetCategory c = category.getValue();
            String d = description.getText();
            BigDecimal v = value.getAmount();
            LocalDate when = date.getValue();
            save.setLoading(true);
            Async.run(() -> existing == null ? ledgerController.addAsset(c, d, v, when)
                    : ledgerController.editAsset(existing.getAssetId(), v, when), (Result<LedgerView> r) -> {
                save.setLoading(false);
                handleAssetResult(r, descRow, valueRow, dateRow);
            });
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, spacer, cancel, save);
        Modal.show(new VBox(14, title, catRow, descRow, valueRow, dateRow, buttons), 480, null);
    }

    private void handleAssetResult(Result<LedgerView> r, FormRow descRow, FormRow valueRow, FormRow dateRow) {
        if (r.isOk()) {
            Modal.close();
            afterLedgerChange(r);
            return;
        }
        switch (r.getCode()) {
            case "INVALID_VALUE":
                valueRow.setError(stripField(r.getMessage()));
                break;
            case "FUTURE_DATE":
                dateRow.setError(stripField(r.getMessage()));
                break;
            case "INVALID_FIELDS":
                descRow.setError(stripField(r.getMessage()));
                break;
            case "POSSIBLE_DUPLICATE":
                ConfirmDialog.ask("Possible duplicate", "An asset with the same description, date and value already "
                        + "exists. Add anyway?", "Add anyway", false,
                        () -> Async.run(ledgerController::confirmDuplicate, this::afterLedgerChange),
                        ledgerController::cancelDuplicate);
                break;
            default:
                Toast.show(r.getMessage(), Variant.DANGER);
                break;
        }
    }

    private void afterLedgerChange(Result<LedgerView> r) {
        if (r.isOk()) {
            Toast.show("Asset ledger updated", Variant.SUCCESS);
            showLedger(r);
        } else {
            Toast.show(r.getMessage(), Variant.DANGER);
            loadLedger();      // show the ledger as it is in the database
        }
    }

    private static String stripField(String message) {
        int colon = message.indexOf(':');
        return colon < 0 ? message : message.substring(colon + 1).trim();
    }
}
