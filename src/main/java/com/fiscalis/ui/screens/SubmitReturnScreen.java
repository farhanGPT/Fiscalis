package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.SubmitReturnController;
import com.fiscalis.controller.view.SubmissionAck;
import com.fiscalis.controller.view.SubmitChecklist;
import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.ConfirmDialog;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PdfSaver;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.SummaryBar;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Navigator;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** S6 Submit Return (UC7): checklist, final summary, declaration, then the acknowledgement. */
public class SubmitReturnScreen extends BaseScreen {

    private final SubmitReturnController controller;
    private SubmitChecklist checklist;
    private final VBox problems = new VBox(10);

    public SubmitReturnScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new SubmitReturnController(ctx);
    }

    @Override
    public String getTitle() {
        return "Submit Return";
    }

    @Override
    public String getBreadcrumb() {
        return "Final check and submission · TY" + year();
    }

    @Override
    public void onShow() {
        loading.show();
        int y = year();
        Async.run(() -> controller.openSubmit(y), (Result<SubmitChecklist> r) -> {
            loading.hide();
            if (r.isOk()) {
                checklist = r.getValue();
                render();
            } else if ("NO_DRAFT".equals(r.getCode())) {
                PrimaryButton start = new PrimaryButton("Start Form 114", "fas-file-invoice-dollar");
                start.setOnAction(e -> shell.navigate(Navigator.FORM_114));
                showBlocking("fas-paper-plane", "Nothing to submit yet", r.getMessage(), start);
            } else {
                showLoadError(r);
            }
        });
    }

    private void render() {
        SectionHeader header = new SectionHeader("Submit return TY" + checklist.taxYear(),
                "Check everything once more. A submitted return is locked and cannot go back to Draft.");
        header.addAction(new StatusPill(checklist.stateName(), StatusPill.forState(checklist.stateName())));
        page.getChildren().setAll(header);

        if (!checklist.stateName().equals("Draft")) {
            Banner b = new Banner("fas-lock", "This return is " + checklist.stateName() + " and locked for editing", Variant.INFO);
            if (checklist.stateName().equals("Submitted")) {
                GhostButton psid = new GhostButton("Go to PSID payments", "fas-receipt");
                psid.setOnAction(e -> shell.navigate(Navigator.PSID));
                b.addAction(psid);
            }
            page.getChildren().add(b);
            if (checklist.summary() != null) {
                page.getChildren().add(summaryCard(checklist.summary()));
            }
            return;
        }

        page.getChildren().addAll(checklistCard(), problems);
        if (checklist.summary() != null) {
            page.getChildren().add(summaryCard(checklist.summary()));
        }
        page.getChildren().add(declarationCard());
    }

    private Card checklistCard() {
        Card card = new Card("Pre-submit checklist");
        card.getBody().getChildren().add(check("Form 114 complete", checklist.form114Complete(), "Open Form 114", Navigator.FORM_114));
        card.getBody().getChildren().add(check("Form 116 saved", checklist.form116Saved(), "Open Form 116", Navigator.FORM_116));
        String balancedText = checklist.balanced() ? "Wealth statement balanced"
                : "Wealth statement balanced" + (checklist.variance() == null ? "" : "  (gap " + Money.formatSignedPkr(checklist.variance()) + ")");
        card.getBody().getChildren().add(check(balancedText, checklist.balanced(), "Open reconciler", Navigator.FORM_116));
        return card;
    }

    private HBox check(String text, boolean ok, String linkText, String screen) {
        Label l = new Label(text);
        l.setStyle(ok ? "" : "-fx-font-weight: 600;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(10, Icons.of(ok ? "fas-check-circle" : "fas-times-circle", 18, ok ? "icon-success" : "icon-danger"), l, spacer);
        if (!ok) {
            GhostButton link = new GhostButton(linkText, "fas-arrow-right");
            link.setOnAction(e -> shell.navigate(screen));
            row.getChildren().add(link);
        }
        row.getStyleClass().add("check-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Card summaryCard(ReturnSummary s) {
        Card card = new Card("Final summary");
        card.addTitleAction(new StatusPill(s.strategyName(), Variant.INFO));
        card.getBody().getChildren().add(SummaryBar.breakdownGrid(s));
        return card;
    }

    private Card declarationCard() {
        Card card = new Card("Declaration");
        CheckBox declare = new CheckBox("I declare that the information given is correct and complete");
        PrimaryButton submit = new PrimaryButton("Submit Return", "fas-paper-plane");
        // a listener, not a binding: setLoading() also needs to disable the button
        submit.setDisable(true);
        declare.selectedProperty().addListener((obs, was, ticked) -> submit.setDisable(!ticked));
        submit.setOnAction(e -> ConfirmDialog.ask("Submit return TY" + checklist.taxYear() + "?",
                "After submission the return is locked. Form 114 and Form 116 become read-only.",
                "Submit", false, () -> submit(submit)));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, declare, spacer, submit);
        row.setAlignment(Pos.CENTER_LEFT);
        card.getBody().getChildren().add(row);
        return card;
    }

    private void submit(PrimaryButton button) {
        problems.getChildren().clear();
        button.setLoading(true);
        String returnId = checklist.returnId();
        Async.run(() -> {
            Result<ReturnSummary> checked = controller.submitReturn(returnId);
            if (!checked.isOk()) {
                return checked.<SubmissionAck>asFailure();
            }
            return controller.confirmSubmission(true);
        }, (Result<SubmissionAck> r) -> {
            button.setLoading(false);
            if (r.isOk()) {
                showAcknowledgement(r.getValue());
                return;
            }
            handleFailure(r);
        });
    }

    private void handleFailure(Result<SubmissionAck> r) {
        switch (r.getCode()) {
            case "VALIDATION_ERRORS":
                VBox list = new VBox(6);
                for (String error : r.getErrors()) {
                    list.getChildren().add(errorLink(error));
                }
                Card card = new Card("Fix these before submitting");
                card.getBody().getChildren().add(list);
                card.getStyleClass().add("card-error");
                problems.getChildren().setAll(card);
                break;
            case "NOT_BALANCED":
                Banner b = new Banner("fas-balance-scale", r.getMessage(), Variant.DANGER);
                PrimaryButton fix = new PrimaryButton("Open Form 116");
                fix.setOnAction(e -> shell.navigate(Navigator.FORM_116));
                b.addAction(fix);
                problems.getChildren().setAll(b);
                break;
            case "NOT_DRAFT":
                problems.getChildren().setAll(new Banner("fas-lock", r.getMessage(), Variant.INFO));
                break;
            default:
                Toast.show(r.getMessage(), Variant.DANGER);
                break;
        }
    }

    /** "income: message" -> a link to the screen that owns the field. */
    private HBox errorLink(String error) {
        String field = error.substring(0, Math.max(0, error.indexOf(':')));
        Label l = new Label(error.substring(error.indexOf(':') + 1).trim());
        l.getStyleClass().add("error-text");
        GhostButton go = new GhostButton("Fix in Form 114", "fas-arrow-right");
        go.setOnAction(e -> shell.navigate(Navigator.FORM_114));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(8, Icons.of("fas-times-circle", 14, "icon-danger"), l, spacer, go);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setUserData(field);
        return row;
    }

    private void showAcknowledgement(SubmissionAck ack) {
        shell.refreshIdentity();
        Toast.show("Return TY" + ack.taxYear() + " submitted", Variant.SUCCESS);
        Card card = new Card();
        card.getStyleClass().add("celebrate");
        Label title = new Label("Return submitted");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        Label when = new Label("Received on " + Dates.format(ack.submissionDateTime()) + " · Tax year " + ack.taxYear());
        when.getStyleClass().add("muted-14");
        Label net = new Label(ack.netPayable().signum() < 0
                ? "Refundable " + Money.formatPkr(ack.netPayable().negate())
                : "Net payable " + Money.formatPkr(ack.netPayable()));
        net.getStyleClass().add("money-big");

        HBox buttons = new HBox(10);
        if (ack.canGeneratePsid()) {
            PrimaryButton psid = new PrimaryButton("Generate PSID", "fas-receipt");
            psid.setOnAction(e -> shell.navigate(Navigator.PSID));
            buttons.getChildren().add(psid);
        }
        SecondaryButton print = new SecondaryButton("Print acknowledgement", "fas-print");
        print.setOnAction(e -> PdfSaver.save(controller.exportAcknowledgement(), print));
        buttons.getChildren().add(print);

        VBox body = new VBox(12, Icons.of("fas-check-circle", 44, "icon-success"), title, when,
                new StatusPill("ATL: " + ack.newAtlStatus().label(), Variant.SUCCESS), net, buttons);
        card.getBody().getChildren().add(body);
        card.setMaxWidth(640);
        page.getChildren().setAll(new SectionHeader("Submit return TY" + ack.taxYear(), "Acknowledgement"), card);
    }
}
