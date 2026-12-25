package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.FileReturnController;
import com.fiscalis.controller.view.Form114View;
import com.fiscalis.domain.IncomeCodes;
import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.domain.WithholdingCodes;
import com.fiscalis.payroll.Employee;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.ConfirmDialog;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Modal;
import com.fiscalis.ui.components.MoneyField;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Stepper;
import com.fiscalis.ui.components.SummaryBar;
import com.fiscalis.ui.components.Tables;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Navigator;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.util.Duration;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * S4 Form 114 (UC3): three-step wizard with a live SummaryBar. Every valid change calls the
 * controller (in memory, no database) and the bar updates at once; Save Draft writes to MySQL.
 */
public class Form114Screen extends BaseScreen {

    private final FileReturnController controller;
    private final SummaryBar summaryBar = new SummaryBar();
    private final BorderPane frame = new BorderPane();
    private final Stepper stepper = new Stepper("Income", "Withholding & credits", "Review");
    private final VBox stepContent = new VBox(16);
    private final Map<String, MoneyField> fields = new LinkedHashMap<>();
    private final PrimaryButton saveButton = new PrimaryButton("Save Draft", "fas-save");
    private Form114View view;
    private MoneyField creditsField;
    private Banner infoBox;
    private int currentStep;
    private boolean stepRendered;

    public Form114Screen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new FileReturnController(ctx);
        frame.setCenter(getRoot());
        saveButton.setOnAction(e -> save(null));
        summaryBar.addAction(saveButton);
        stepper.onStepClicked(this::showStep);
    }

    @Override
    public Node getView() {
        return frame;
    }

    @Override
    public String getTitle() {
        return "Form 114 Income";
    }

    @Override
    public String getBreadcrumb() {
        return "Income tax return · TY" + year();
    }

    @Override
    public void onShow() {
        loading.show();
        int y = year();
        Async.run(() -> controller.openForm114(y), (Result<Form114View> r) -> {
            loading.hide();
            if (r.isOk()) {
                view = r.getValue();
                render();
            } else if ("NO_DRAFT".equals(r.getCode())) {
                PrimaryButton reg = new PrimaryButton("Register NTN", "fas-id-card");
                reg.setOnAction(e -> shell.navigate(Navigator.REGISTER_NTN));
                showBlocking("fas-id-card", "Register your NTN first", "You need an NTN and a taxpayer category to file Form 114.", reg);
            } else {
                showLoadError(r);
            }
        });
    }

    /** UC3 7a: unsaved changes -> Save draft / Discard / Stay. */
    @Override
    public boolean confirmLeave(Runnable proceed) {
        if (!controller.hasUnsavedChanges()) {
            return true;
        }
        ConfirmDialog.choose("Unsaved changes", "You have changes in Form 114 that are not saved.",
                "Save draft", () -> save(proceed),
                "Discard", () -> {
                    controller.discardDraft();
                    proceed.run();
                },
                "Stay");
        return false;
    }

    // ------------------------------------------------------------------ layout

    private void render() {
        TaxReturn r = view.taxReturn();
        boolean locked = !view.editable() || view.configMissing();
        SectionHeader header = new SectionHeader("Form 114 — Income tax return TY" + r.getTaxYear(),
                "Enter your income for 1 July " + (r.getTaxYear() - 1) + " to 30 June " + r.getTaxYear()
                        + ". Your tax updates as you type.");
        header.addAction(new StatusPill(r.getIncomeSourceType().label(), Variant.INFO));
        header.addAction(new StatusPill(r.getStateName(), StatusPill.forState(r.getStateName())));
        if (!locked) {
            header.addAction(categoryMenu());
        }
        page.getChildren().setAll(header);

        if (view.configMissing()) {
            page.getChildren().add(new Banner("fas-ban", "No tax configuration for " + r.getTaxYear()
                    + ". Calculation is blocked until the Finance Act rates are added.", Variant.DANGER));
        } else if (!view.editable()) {
            page.getChildren().add(new Banner("fas-lock", "This return is " + r.getStateName()
                    + " and locked for editing", Variant.INFO));
        }
        page.getChildren().addAll(stepper, stepContent);

        buildFields(r, locked);
        saveButton.setDisable(locked);
        frame.setBottom(summaryBar);
        summaryBar.update(view.summary());
        showStep(0);
    }

    private MenuButton categoryMenu() {
        MenuButton menu = new MenuButton("Change category");
        menu.getStyleClass().add("btn-secondary");
        for (TaxpayerCategory c : view.categories()) {
            if (c == view.taxReturn().getIncomeSourceType()) {
                continue;
            }
            MenuItem item = new MenuItem(c.label());
            item.setOnAction(e -> ConfirmDialog.ask("Change category to " + c.label() + "?",
                    "The income sections change. Entries that do not exist in " + c.label()
                            + " are removed, and tax is recalculated with the new method.",
                    "Change category", false, () -> changeCategory(c)));
            menu.getItems().add(item);
        }
        return menu;
    }

    private void changeCategory(TaxpayerCategory c) {
        Result<ReturnSummary> r = controller.changeCategory(c);
        if (!r.isOk()) {
            Toast.show(r.getMessage(), Variant.DANGER);
            return;
        }
        Toast.show("Category changed to " + c.label() + ". Remember to save the draft.", Variant.INFO);
        view = new Form114View(controller.getTaxReturn(), r.getValue(), view.categories(), view.editable(),
                view.configMissing(), view.filer(), view.isNew());
        render();
    }

    /** One MoneyField per code; changes go to the controller only when the value is valid. */
    private void buildFields(TaxReturn r, boolean locked) {
        fields.clear();
        for (String code : IncomeCodes.codesFor(r.getIncomeSourceType())) {
            MoneyField f = moneyField(locked);
            f.setAmount(r.getIncomeAmount(code));
            f.onAmountChanged(amount -> apply(controller.enterIncome(code, orZero(amount))));
            fields.put(code, f);
        }
        for (String code : WithholdingCodes.all()) {
            MoneyField f = moneyField(locked);
            f.setAmount(r.getWithholdingAmount(code));
            f.onAmountChanged(amount -> apply(controller.enterWithholding(code, orZero(amount))));
            fields.put(code, f);
        }
        creditsField = moneyField(locked);
        creditsField.setAmount(r.getTaxCredits());
        creditsField.onAmountChanged(amount -> apply(controller.setTaxCredits(orZero(amount))));
    }

    private MoneyField moneyField(boolean locked) {
        MoneyField f = new MoneyField();
        f.setDisable(locked);
        f.setPrefWidth(220);
        return f;
    }

    private static BigDecimal orZero(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private void apply(Result<ReturnSummary> r) {
        if (r.isOk()) {
            summaryBar.update(r.getValue());
            refreshInfoBox(r.getValue());
        } else {
            Toast.show(r.getMessage(), Variant.DANGER);
        }
    }

    // ------------------------------------------------------------------ steps

    private void showStep(int index) {
        stepper.setCurrent(index);
        if (index == 0) {
            stepContent.getChildren().setAll(incomeStep(), nav(index));
        } else if (index == 1) {
            stepContent.getChildren().setAll(withholdingStep(), nav(index));
        } else {
            stepContent.getChildren().setAll(reviewStep(), nav(index));
        }
        stepContent.setOpacity(0);
        double startX = stepRendered ? (index > currentStep ? 12 : -12) : 0;
        stepContent.setTranslateX(startX);
        FadeTransition fade = new FadeTransition(Duration.millis(190), stepContent);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition glide = new TranslateTransition(Duration.millis(210), stepContent);
        glide.setFromX(startX);
        glide.setToX(0);
        glide.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fade, glide).play();
        currentStep = index;
        stepRendered = true;
    }

    private HBox nav(int index) {
        HBox box = new HBox(10);
        box.setAlignment(Pos.CENTER_RIGHT);
        if (index > 0) {
            SecondaryButton back = new SecondaryButton("Back", "fas-arrow-left");
            back.setOnAction(e -> showStep(index - 1));
            box.getChildren().add(back);
        }
        if (index < 2) {
            SecondaryButton next = new SecondaryButton(index == 0 ? "Next: Withholding" : "Next: Review", "fas-arrow-right");
            next.setOnAction(e -> showStep(index + 1));
            box.getChildren().add(next);
        }
        return box;
    }

    private Card incomeStep() {
        TaxReturn r = view.taxReturn();
        Card card = new Card(r.getIncomeSourceType().label() + " income");
        if (r.getIncomeSourceType() == TaxpayerCategory.SALARIED && view.editable() && !view.configMissing()) {
            GhostButton importButton = new GhostButton("Import from payroll", "fas-file-import");
            importButton.setOnAction(e -> openPayrollImport());
            card.addTitleAction(importButton);
        }
        GridPane grid = grid();
        int i = 0;
        for (String code : IncomeCodes.codesFor(r.getIncomeSourceType())) {
            FormRow row = new FormRow(IncomeCodes.label(code), fields.get(code), IncomeCodes.help(code));
            fields.get(code).bindRow(row);
            grid.add(row, i % 2, i / 2);
            i++;
        }
        card.getBody().getChildren().add(grid);
        return card;
    }

    private VBox withholdingStep() {
        Card card = new Card("Tax already deducted (withholding)");
        GridPane grid = grid();
        int i = 0;
        for (String code : WithholdingCodes.all()) {
            FormRow row = new FormRow(WithholdingCodes.label(code), fields.get(code));
            fields.get(code).bindRow(row);
            grid.add(row, i % 2, i / 2);
            i++;
        }
        card.getBody().getChildren().add(grid);

        Card credits = new Card("Tax credits");
        FormRow row = new FormRow("Tax credits (donations, pension contributions)", creditsField,
                "Reduces your tax, but never below zero.");
        creditsField.bindRow(row);
        credits.getBody().getChildren().add(row);

        infoBox = new Banner("fas-info-circle", "", Variant.WARNING);
        refreshInfoBox(controller.getTaxReturn().getSummary());
        return new VBox(16, card, credits, infoBox);
    }

    /** Explains extra charges: non-filer surcharge and late filing penalty. */
    private void refreshInfoBox(ReturnSummary s) {
        if (infoBox == null) {
            return;
        }
        StringBuilder text = new StringBuilder();
        if (!view.filer() && view.editable()) {
            text.append("Non-filer surcharge applies (you are not on the Active Taxpayer List). ");
        }
        if (s.daysLate() > 0) {
            text.append("Late filing penalty applies: ").append(s.daysLate()).append(" days after the deadline.");
        }
        infoBox.setMessage(text.toString());
        infoBox.showIf(text.length() > 0);
    }

    private Card reviewStep() {
        ReturnSummary s = controller.getTaxReturn().getSummary();
        Card card = new Card("Review");
        card.addTitleAction(new StatusPill(s.strategyName(), Variant.INFO));
        Label net = new Label(s.refundable() ? "Refundable " + Money.formatPkr(s.netPayable().negate())
                : "Net payable " + Money.formatPkr(s.netPayable()));
        net.getStyleClass().add("money-big");
        net.getStyleClass().add(s.refundable() ? "net-refund" : "net-payable");
        card.getBody().getChildren().addAll(SummaryBar.breakdownGrid(s), net);
        if (view.editable() && !view.configMissing()) {
            PrimaryButton save = new PrimaryButton("Save Draft", "fas-save");
            save.setOnAction(e -> save(null));
            HBox row = new HBox(save);
            row.setAlignment(Pos.CENTER_RIGHT);
            card.getBody().getChildren().add(row);
        }
        return card;
    }

    private GridPane grid() {
        GridPane grid = new GridPane();
        grid.setHgap(28);
        grid.setVgap(14);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);
        return grid;
    }

    // ------------------------------------------------------------------ actions

    private void save(Runnable afterSave) {
        for (MoneyField f : fields.values()) {
            if (!f.isValid()) {
                Toast.show("Fix the highlighted fields first", Variant.WARNING);
                return;
            }
        }
        saveButton.setLoading(true);
        loading.show();
        Async.run(controller::saveDraft, (Result<Void> r) -> {
            saveButton.setLoading(false);
            loading.hide();
            if (r.isOk()) {
                Toast.show("Draft saved", Variant.SUCCESS);
                if (afterSave != null) {
                    afterSave.run();
                }
            } else {
                Toast.show(r.getMessage(), Variant.DANGER);
            }
        });
    }

    /** Phase 6: fill the salary section from a payroll employee (SalaryIncomeSource). */
    private void openPayrollImport() {
        Label title = new Label("Import from payroll");
        title.getStyleClass().add("modal-title");
        Label hint = new Label("Choose an employee. Basic pay and salary tax are filled from the payroll module.");
        hint.getStyleClass().add("muted-14");
        hint.setWrapText(true);

        TableView<Employee> table = Tables.table();
        table.getColumns().add(Tables.text("Name", Employee::getName));
        table.getColumns().add(Tables.text("Job title", Employee::getJobTitle));
        table.getColumns().add(Tables.text("Category", Employee::getCategory));
        table.getColumns().add(Tables.numeric("Gross", e -> Money.format(e.getAnnualGrossIncome())));
        table.getColumns().add(Tables.numeric("Tax", e -> Money.format(e.getWithholdingTax())));
        table.getItems().setAll(controller.payrollEmployees());
        table.setPrefHeight(330);

        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> Modal.close());
        PrimaryButton importButton = new PrimaryButton("Import", "fas-file-import");
        importButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        importButton.setOnAction(e -> {
            Employee chosen = table.getSelectionModel().getSelectedItem();
            Result<ReturnSummary> r = controller.importSalary(chosen);
            Modal.close();
            if (!r.isOk()) {
                Toast.show(r.getMessage(), Variant.DANGER);
                return;
            }
            refreshFieldsFromReturn();
            apply(r);
            Toast.show("Imported salary of " + chosen.getName(), Variant.SUCCESS);
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, spacer, cancel, importButton);
        Modal.show(new VBox(14, title, hint, table, buttons), 760, null);
    }

    private void refreshFieldsFromReturn() {
        for (Map.Entry<String, MoneyField> e : fields.entrySet()) {
            e.getValue().setAmount(controller.amountFor(e.getKey()));
        }
    }
}
