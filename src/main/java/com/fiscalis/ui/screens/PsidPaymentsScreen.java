package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.PaymentController;
import com.fiscalis.controller.PsidController;
import com.fiscalis.controller.view.PaymentOptions;
import com.fiscalis.controller.view.PsidView;
import com.fiscalis.controller.view.ReturnRow;
import com.fiscalis.document.CprReceipt;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.domain.PaymentStatus;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.EmptyState;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.Modal;
import com.fiscalis.ui.components.PdfSaver;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Tables;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/** S7 PSID payments: generate a payment slip (UC8) and pay it through the simulated bank (UC9). */
public class PsidPaymentsScreen extends BaseScreen {

    private final PsidController psidController;
    private final PaymentController paymentController;
    private final TableView<ReturnRow> returns = Tables.table();
    private final VBox detail = new VBox(16);
    private String selectedReturnId;

    public PsidPaymentsScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        psidController = new PsidController(ctx);
        paymentController = new PaymentController(ctx);
        returns.getColumns().add(Tables.text("Tax year", r -> "TY" + r.taxYear()));
        returns.getColumns().add(Tables.node("State", r -> new StatusPill(r.stateName(), StatusPill.forState(r.stateName()))));
        returns.getColumns().add(Tables.numeric("Net payable", r -> Money.format(r.netPayable())));
        returns.setPrefHeight(260);
        returns.setPlaceholder(new Label("No returns yet"));
        returns.getSelectionModel().selectedItemProperty().addListener((obs, o, row) -> {
            if (row != null) {
                selectReturn(row.returnId());
            }
        });
    }

    @Override
    public String getTitle() {
        return "PSID Payments";
    }

    @Override
    public String getBreadcrumb() {
        return "Payment slips and receipts";
    }

    @Override
    public void onShow() {
        loading.show();
        Async.run(psidController::listReturns, (Result<List<ReturnRow>> r) -> {
            loading.hide();
            if (!r.isOk()) {
                showLoadError(r);
                return;
            }
            render(r.getValue());
        });
    }

    private void render(List<ReturnRow> rows) {
        SectionHeader header = new SectionHeader("PSID payments",
                "Generate a Payment Slip ID for a submitted return and pay it by Online Banking or ATM.");
        Card left = new Card("Your returns");
        left.getBody().getChildren().add(returns);
        left.setPrefWidth(380);
        left.setMinWidth(340);
        HBox.setHgrow(detail, Priority.ALWAYS);
        HBox body = new HBox(20, left, detail);
        page.getChildren().setAll(header, body);
        returns.getItems().setAll(rows);
        if (rows.isEmpty()) {
            detail.getChildren().setAll(new EmptyState("fas-receipt", "No returns yet", "Submit a return to generate a PSID."));
            return;
        }
        ReturnRow preferred = rows.get(0);
        for (ReturnRow row : rows) {
            if (row.taxYear() == year()) {
                preferred = row;
            }
        }
        returns.getSelectionModel().select(preferred);
    }

    // ------------------------------------------------------------------ UC8

    private void selectReturn(String returnId) {
        selectedReturnId = returnId;
        Async.run(() -> psidController.selectReturn(returnId), (Result<PsidView> r) -> {
            if (r.isOk()) {
                showDetail(r.getValue(), null);
            } else {
                detail.getChildren().setAll(new Banner("fas-exclamation-circle", r.getMessage(), Variant.DANGER));
            }
        });
    }

    private void refresh(PaymentSlip highlight) {
        String id = selectedReturnId;
        Async.run(() -> psidController.selectReturn(id), (Result<PsidView> r) -> {
            if (r.isOk()) {
                showDetail(r.getValue(), highlight);
            }
        });
    }

    private void showDetail(PsidView v, PaymentSlip highlight) {
        Card payable = new Card("Tax year " + v.taxYear());
        payable.addTitleAction(new StatusPill(v.stateName(), StatusPill.forState(v.stateName())));
        boolean refund = v.netPayable().signum() < 0;
        Label amount = new Label(Money.formatPkr(v.netPayable().abs()));
        amount.getStyleClass().add("money-huge");
        Label caption = new Label(refund ? "Refundable" : "Net payable");
        caption.getStyleClass().add("muted-14");
        PrimaryButton generate = new PrimaryButton("Generate PSID", "fas-receipt");
        generate.setOnAction(e -> generate(generate));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, new VBox(2, caption, amount), spacer, generate);
        top.setAlignment(Pos.CENTER_LEFT);
        payable.getBody().getChildren().add(top);
        detail.getChildren().setAll(payable);

        if (highlight != null) {
            detail.getChildren().add(slipCard(highlight));
        }
        Card slips = new Card("Payment slips");
        if (v.existingSlips().isEmpty()) {
            Label none = new Label("No slips issued for this return yet.");
            none.getStyleClass().add("muted-14");
            slips.getBody().getChildren().add(none);
        }
        for (PaymentSlip s : v.existingSlips()) {
            slips.getBody().getChildren().add(slipRow(s));
        }
        detail.getChildren().add(slips);
    }

    private void generate(PrimaryButton button) {
        button.setLoading(true);
        Async.run(psidController::generatePsid, (Result<PaymentSlip> r) -> {
            button.setLoading(false);
            if (r.isOk()) {
                Toast.show("PSID generated", Variant.SUCCESS);
                refresh(r.getValue());
                return;
            }
            switch (r.getCode()) {
                case "UNPAID_EXISTS":
                    askReuseOrReplace(r.getValue());
                    break;
                case "NOT_SUBMITTED":
                case "NO_PAYMENT_DUE":
                    detail.getChildren().add(1, new Banner("fas-info-circle", r.getMessage(), Variant.INFO));
                    break;
                case "PENDING_RECONCILIATION":
                    Toast.show(r.getMessage(), Variant.WARNING);
                    break;
                default:
                    Toast.show(r.getMessage(), Variant.DANGER);
                    break;
            }
        });
    }

    /** UC8 3a: an unpaid slip already exists. */
    private void askReuseOrReplace(PaymentSlip existing) {
        Label title = new Label("An unpaid slip already exists");
        title.getStyleClass().add("modal-title");
        Label text = new Label("PSID " + existing.getFormattedPsid() + " for " + Money.formatPkr(existing.getAmountDue())
                + " is still unpaid. Reuse it, or cancel it and generate a new one?");
        text.setWrapText(true);
        text.getStyleClass().add("muted-14");
        SecondaryButton reuse = new SecondaryButton("Reuse existing");
        reuse.setOnAction(e -> {
            Modal.close();
            Result<PaymentSlip> r = psidController.reuseExisting();
            if (r.isOk()) {
                refresh(r.getValue());
            }
        });
        PrimaryButton replace = new PrimaryButton("Cancel it and generate new");
        replace.setOnAction(e -> {
            Modal.close();
            Async.run(psidController::cancelAndGenerateNew, (Result<PaymentSlip> r) -> {
                if (r.isOk()) {
                    Toast.show("Old slip cancelled, new PSID generated", Variant.SUCCESS);
                    refresh(r.getValue());
                } else {
                    Toast.show(r.getMessage(), Variant.DANGER);
                }
            });
        });
        GhostButton close = new GhostButton("Close").muted();
        close.setOnAction(e -> Modal.close());
        HBox buttons = new HBox(10, close, reuse, replace);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Modal.show(new VBox(14, title, text, buttons), 520, null);
    }

    /** Printable slip: PSID in large grouped digits. */
    private VBox slipCard(PaymentSlip s) {
        Label head = new Label("PAYMENT SLIP ID (PSID)");
        head.getStyleClass().add("section-label");
        Label psid = new Label(s.getFormattedPsid());
        psid.getStyleClass().add("psid-number");
        GridPane info = new GridPane();
        info.setHgap(32);
        info.setVgap(6);
        info.addRow(0, muted("NTN"), muted("Tax year"), muted("Amount"), muted("Due date"));
        info.addRow(1, bold(s.getNtn()), bold("TY" + s.getTaxYear()), bold(Money.formatPkr(s.getAmountDue())),
                bold(Dates.format(s.getDueDate())));
        VBox slip = new VBox(10, head, psid, info);
        slip.getStyleClass().add("slip");
        SecondaryButton print = new SecondaryButton("Print", "fas-print");
        print.setOnAction(e -> PdfSaver.print(slip));
        SecondaryButton pdf = new SecondaryButton("Save as PDF", "fas-download");
        pdf.setOnAction(e -> savePdf(s.getPsidNumber(), pdf));
        HBox actions = new HBox(10, print, pdf);
        if (!s.isPaid()) {
            PrimaryButton pay = new PrimaryButton("Pay Now", "fas-credit-card");
            pay.setOnAction(e -> payNow(s.getPsidNumber()));
            actions.getChildren().add(pay);
        }
        return new VBox(10, slip, actions);
    }

    private HBox slipRow(PaymentSlip s) {
        Label psid = new Label(s.getFormattedPsid());
        psid.getStyleClass().add("mono");
        psid.setStyle("-fx-font-weight: bold;");
        Label meta = new Label(Money.formatPkr(s.getAmountDue()) + " · due " + Dates.format(s.getDueDate()));
        meta.getStyleClass().add("muted");
        VBox left = new VBox(2, psid, meta);
        HBox.setHgrow(left, Priority.ALWAYS);
        StatusPill pill = new StatusPill(s.getPaymentStatus().label(), statusVariant(s.getPaymentStatus()));
        HBox row = new HBox(10, left, pill);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("row-divider-wide");
        GhostButton pdf = new GhostButton("PDF", "fas-download");
        pdf.setOnAction(e -> savePdf(s.getPsidNumber(), pdf));
        row.getChildren().add(pdf);
        if (s.getPaymentStatus() == PaymentStatus.UNPAID) {
            PrimaryButton pay = new PrimaryButton("Pay Now", "fas-credit-card");
            pay.getStyleClass().add("btn-small");
            pay.setOnAction(e -> payNow(s.getPsidNumber()));
            row.getChildren().add(pay);
        } else if (s.isPaid()) {
            GhostButton cpr = new GhostButton("View CPR", "fas-receipt");
            cpr.setOnAction(e -> payNow(s.getPsidNumber()));    // ALREADY_PAID returns the CPR
            row.getChildren().add(cpr);
        }
        return row;
    }

    private static Variant statusVariant(PaymentStatus status) {
        if (status == PaymentStatus.PAID) {
            return Variant.SUCCESS;
        }
        if (status == PaymentStatus.PENDING_RECONCILIATION) {
            return Variant.WARNING;
        }
        return Variant.NEUTRAL;
    }

    private void savePdf(String psid, javafx.scene.Node owner) {
        Async.run(() -> psidController.exportSlipPdf(psid), r -> PdfSaver.save(r, owner));
    }

    // ------------------------------------------------------------------ UC9

    private void payNow(String psid) {
        Async.run(() -> paymentController.payNow(psid), (Result<PaymentOptions> r) -> {
            if (r.isOk()) {
                showPaymentDialog(r.getValue());
            } else if ("ALREADY_PAID".equals(r.getCode()) && r.getValue() != null) {
                showReceipt(r.getValue().existingReceipt(), "This slip is already paid");
            } else if ("PENDING_RECONCILIATION".equals(r.getCode())) {
                Toast.show(r.getMessage(), Variant.WARNING);
            } else {
                Toast.show(r.getMessage(), Variant.DANGER);
            }
        });
    }

    private void showPaymentDialog(PaymentOptions options) {
        Label title = new Label("Pay PSID");
        title.getStyleClass().add("modal-title");
        Label amount = new Label(Money.formatPkr(options.amount()));
        amount.getStyleClass().add("money-huge");
        Label psid = new Label("PSID " + options.psid());
        psid.getStyleClass().add("muted-14");

        PaymentMethod[] chosen = new PaymentMethod[1];
        HBox methods = new HBox(12);
        Banner message = new Banner("fas-exclamation-circle", "", Variant.DANGER);
        message.showIf(false);
        PrimaryButton confirm = new PrimaryButton("Confirm payment", "fas-lock");
        confirm.setDisable(true);
        for (PaymentMethod m : options.methods()) {
            VBox card = new VBox(8, Icons.of(m == PaymentMethod.ATM ? "fas-money-check" : "fas-university", 26, "icon-success"),
                    new Label(m.label()));
            card.getStyleClass().add("method-card");
            card.setOnMouseClicked(e -> {
                chosen[0] = m;
                for (javafx.scene.Node n : methods.getChildren()) {
                    n.getStyleClass().remove("method-card-selected");
                }
                card.getStyleClass().add("method-card-selected");
                confirm.setDisable(false);
            });
            card.setUserData(m);
            methods.getChildren().add(card);
        }

        VBox working = new VBox(10, new Label("Contacting bank..."));
        working.setAlignment(Pos.CENTER);
        working.setVisible(false);
        working.setManaged(false);

        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> {
            paymentController.cancelPayment();
            Modal.close();
        });
        confirm.setOnAction(e -> {
            message.showIf(false);
            working.setVisible(true);
            working.setManaged(true);
            methods.setDisable(true);
            confirm.setLoading(true);
            PaymentMethod method = chosen[0];
            Async.run(() -> paymentController.confirmPayment(method), (Result<CprReceipt> r) -> {
                working.setVisible(false);
                working.setManaged(false);
                methods.setDisable(false);
                confirm.setLoading(false);
                if (r.isOk()) {
                    Modal.close();
                    showReceipt(r.getValue(), "Payment successful");
                    refresh(null);
                    reloadReturnTable();
                    return;
                }
                if ("PENDING_RECONCILIATION".equals(r.getCode())) {
                    message.setVariant(Variant.WARNING);
                    confirm.setDisable(true);
                } else {
                    message.setVariant(Variant.DANGER);    // DECLINED: slip stays unpaid, try again
                }
                message.setMessage(r.getMessage());
                message.showIf(true);
            });
        });
        HBox buttons = new HBox(10, cancel, confirm);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Label choose = new Label("Choose how to pay");
        choose.getStyleClass().add("field-label");
        Modal.show(new VBox(14, title, psid, amount, choose, methods, working, message, buttons), 520,
                paymentController::cancelPayment);
    }

    private void reloadReturnTable() {
        Async.run(psidController::listReturns, (Result<List<ReturnRow>> r) -> {
            if (r.isOk()) {
                String keep = selectedReturnId;
                returns.getItems().setAll(r.getValue());
                for (ReturnRow row : r.getValue()) {
                    if (row.returnId().equals(keep)) {
                        returns.getSelectionModel().select(row);
                    }
                }
            }
        });
    }

    /** CPR card in a modal, with Download PDF and Print. */
    private void showReceipt(CprReceipt cpr, String heading) {
        Label title = new Label(heading);
        title.getStyleClass().add("modal-title");
        Label number = new Label(cpr.getCprNumber());
        number.getStyleClass().add("psid-number");
        GridPane g = new GridPane();
        g.setHgap(24);
        g.setVgap(8);
        g.addRow(0, muted("PSID"), bold(cpr.getPsid()));
        g.addRow(1, muted("Amount paid"), bold(Money.formatPkr(cpr.getAmountPaid())));
        g.addRow(2, muted("Paid on"), bold(Dates.format(cpr.getPaymentDate())));
        g.addRow(3, muted("Method"), bold(cpr.getMethod() == null ? "-" : cpr.getMethod().label()));
        g.addRow(4, muted("Bank reference"), bold(cpr.getReference() == null ? "-" : cpr.getReference()));
        VBox receipt = new VBox(10, Icons.of("fas-check-circle", 36, "icon-success"), muted("COMPUTERISED PAYMENT RECEIPT"), number, g);
        receipt.getStyleClass().add("slip");
        SecondaryButton print = new SecondaryButton("Print", "fas-print");
        print.setOnAction(e -> PdfSaver.print(receipt));
        SecondaryButton pdf = new SecondaryButton("Download PDF", "fas-download");
        pdf.setOnAction(e -> PdfSaver.save(paymentController.downloadCpr(), pdf));
        PrimaryButton done = new PrimaryButton("Done");
        done.setOnAction(e -> Modal.close());
        HBox buttons = new HBox(10, print, pdf, done);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Modal.show(new VBox(14, title, receipt, buttons), 540, null);
        shell.refreshIdentity();
    }

    private static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        return l;
    }

    private static Label bold(String text) {
        Label l = new Label(text == null ? "-" : text);
        l.setStyle("-fx-font-weight: bold;");
        return l;
    }
}
