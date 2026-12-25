package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.AuditNoticeController;
import com.fiscalis.controller.view.NoticeForm;
import com.fiscalis.document.AuditNotice;
import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.ConfirmDialog;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.Modal;
import com.fiscalis.ui.components.PdfSaver;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.Stepper;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/**
 * S11 Issue Notice (UC12): 1 choose section, 2 details, 3 preview and issue.
 * The DocumentFactory renders the text with the Section 177 or Section 122 template.
 */
public class IssueNoticeDialog {

    private final AuditNoticeController controller;
    private final TaxReturn taxReturn;
    private final Runnable onIssued;
    private final Stepper stepper = new Stepper("Section", "Details", "Preview");
    private NoticeForm form;
    private String lineItemsText = "";
    private String reasonText = "";
    private LocalDate deadline = Dates.today().plusDays(14);

    public IssueNoticeDialog(AppContext ctx, TaxReturn taxReturn, Runnable onIssued) {
        this.controller = new AuditNoticeController(ctx);
        this.taxReturn = taxReturn;
        this.onIssued = onIssued;
    }

    public void open() {
        showSectionStep(null);
    }

    private VBox frame(String title, javafx.scene.Node... content) {
        Label t = new Label(title);
        t.getStyleClass().add("modal-title");
        VBox box = new VBox(16, t, stepper);
        box.getChildren().addAll(content);
        return box;
    }

    // ------------------------------------------------------------------ step 1

    private void showSectionStep(String error) {
        stepper.setCurrent(0);
        HBox cards = new HBox(14, sectionCard(NoticeSection.SECTION_177, "fas-search-dollar",
                        "Select the return for a full audit of the items queried."),
                sectionCard(NoticeSection.SECTION_122, "fas-edit",
                        "Propose amending the assessment on definite information."));
        VBox box = frame("Issue notice · TY" + taxReturn.getTaxYear() + " · " + taxReturn.getOwnerName(), cards);
        if (error != null) {
            box.getChildren().add(new Banner("fas-exclamation-circle", error, Variant.DANGER));
        }
        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> Modal.close());
        HBox buttons = new HBox(cancel);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        box.getChildren().add(buttons);
        Modal.show(box, 640, null);
    }

    private VBox sectionCard(NoticeSection section, String icon, String text) {
        Label name = new Label(section.label() + " — " + section.title());
        name.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
        name.setWrapText(true);
        Label d = new Label(text);
        d.getStyleClass().add("muted");
        d.setWrapText(true);
        VBox card = new VBox(8, Icons.of(icon, 22, "icon-danger"), name, d);
        card.getStyleClass().add("role-card");
        card.setPrefWidth(280);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setOnMouseClicked(e -> chooseSection(section));
        card.setUserData(section);
        return card;
    }

    private void chooseSection(NoticeSection section) {
        Async.run(() -> controller.issueNotice(taxReturn.getReturnId(), section), (Result<NoticeForm> r) -> {
            if (r.isOk()) {
                form = r.getValue();
                showDetailsStep(null, null, null);
            } else {
                showSectionStep(r.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------ step 2

    private void showDetailsStep(String lineError, String reasonError, String dateError) {
        stepper.setCurrent(1);
        TextField name = readOnly(form.taxpayerName());
        TextField ntn = readOnly(form.ntn());
        TextField year = readOnly("TY" + form.taxYear());
        HBox header = new HBox(12, grow(new FormRow("Taxpayer", name)), grow(new FormRow("NTN", ntn)),
                grow(new FormRow("Tax year", year)));

        TextArea lineItems = new TextArea(lineItemsText);
        lineItems.setPromptText("e.g. Wealth statement - bank balance");
        lineItems.setPrefRowCount(2);
        lineItems.setWrapText(true);
        TextArea reason = new TextArea(reasonText);
        reason.setPromptText("Grounds for the notice");
        reason.setPrefRowCount(3);
        reason.setWrapText(true);
        DatePicker date = new DatePicker(deadline);
        date.setMaxWidth(Double.MAX_VALUE);
        date.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(empty || !item.isAfter(Dates.today()));
            }
        });
        FormRow lineRow = new FormRow("Line item(s) under query", lineItems);
        FormRow reasonRow = new FormRow("Reason", reason);
        FormRow dateRow = new FormRow("Response deadline", date);
        if (lineError != null) {
            lineRow.setError(lineError);
        }
        if (reasonError != null) {
            reasonRow.setError(reasonError);
        }
        if (dateError != null) {
            dateRow.setError(dateError);
        }

        GhostButton back = new GhostButton("Back", "fas-arrow-left").muted();
        back.setOnAction(e -> showSectionStep(null));
        PrimaryButton preview = new PrimaryButton("Preview", "fas-eye");
        preview.setOnAction(e -> {
            lineItemsText = lineItems.getText();
            reasonText = reason.getText();
            deadline = date.getValue();
            preview.setLoading(true);
            Async.run(() -> controller.submitNoticeDetails(lineItemsText, reasonText, deadline), (Result<AuditNotice> r) -> {
                preview.setLoading(false);
                if (r.isOk()) {
                    showPreviewStep(r.getValue());
                } else if ("INVALID_FIELDS".equals(r.getCode())) {
                    String msg = r.getMessage().substring(r.getMessage().indexOf(':') + 1).trim();
                    showDetailsStep(r.getMessage().startsWith("lineItems") ? msg : null,
                            r.getMessage().startsWith("reason") ? msg : null,
                            r.getMessage().startsWith("deadline") ? msg : null);
                } else {
                    Toast.show(r.getMessage() + " (press Preview to retry)", Variant.DANGER);
                }
            });
        });
        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> Modal.close());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, back, spacer, cancel, preview);
        Modal.show(frame(form.section().label() + " — " + form.section().title(), header, lineRow, reasonRow, dateRow, buttons),
                680, null);
    }

    private static VBox grow(FormRow row) {
        HBox.setHgrow(row, Priority.ALWAYS);
        return row;
    }

    private static TextField readOnly(String value) {
        TextField f = new TextField(value);
        f.setDisable(true);
        return f;
    }

    // ------------------------------------------------------------------ step 3

    private void showPreviewStep(AuditNotice notice) {
        stepper.setCurrent(2);
        Label text = new Label(notice.render());
        text.setWrapText(true);
        VBox paper = new VBox(text);
        paper.getStyleClass().add("paper");
        ScrollPane scroll = new ScrollPane(paper);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(320);

        GhostButton back = new GhostButton("Back", "fas-arrow-left").muted();
        back.setOnAction(e -> showDetailsStep(null, null, null));
        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> Async.run(() -> controller.confirmIssue(false), r -> {
            Modal.close();
            Toast.show("No notice issued", Variant.INFO);
        }));
        PrimaryButton issue = new PrimaryButton("Issue Notice", "fas-gavel");
        issue.setOnAction(e -> ConfirmDialog.ask("Issue this notice?",
                "Notice " + notice.getNoticeId() + " will be sent to " + notice.getTaxpayerName()
                        + ". An issued notice cannot be changed.", "Issue", true,
                () -> confirm(), () -> showPreviewStep(notice)));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, back, spacer, cancel, issue);
        Modal.show(frame("Preview · " + notice.getNoticeId(), scroll, buttons), 720, null);
    }

    private void confirm() {
        Async.run(() -> controller.confirmIssue(true), (Result<AuditNotice> r) -> {
            if (!r.isOk()) {
                Toast.show(r.getMessage(), Variant.DANGER);
                return;
            }
            AuditNotice issued = r.getValue();
            Toast.show("Notice " + issued.getNoticeId() + " issued", Variant.SUCCESS);
            showIssued(issued);
            onIssued.run();
        });
    }

    private void showIssued(AuditNotice issued) {
        Label title = new Label("Notice issued");
        title.getStyleClass().add("modal-title");
        Label id = new Label(issued.getNoticeId());
        id.getStyleClass().add("psid-number");
        Label note = new Label("The return is now Notice Issued. The taxpayer sees the notice under Audit Notices.");
        note.setWrapText(true);
        note.getStyleClass().add("muted-14");
        Label text = new Label(issued.render());
        text.setWrapText(true);
        VBox paper = new VBox(text);
        paper.getStyleClass().add("paper");
        ScrollPane scroll = new ScrollPane(paper);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(260);
        SecondaryButton pdf = new SecondaryButton("Export PDF", "fas-download");
        pdf.setOnAction(e -> Async.run(() -> controller.exportNotice(issued.getNoticeId()), res -> PdfSaver.save(res, pdf)));
        SecondaryButton print = new SecondaryButton("Print", "fas-print");
        print.setOnAction(e -> PdfSaver.print(paper));
        PrimaryButton done = new PrimaryButton("Done");
        done.setOnAction(e -> Modal.close());
        HBox buttons = new HBox(10, pdf, print, done);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Modal.show(new VBox(14, Icons.of("fas-check-circle", 36, "icon-success"), title, id, note, scroll, buttons), 720, null);
    }
}
