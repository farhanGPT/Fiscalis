package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.AuditNoticeController;
import com.fiscalis.document.AuditNotice;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.EmptyState;
import com.fiscalis.ui.components.PdfSaver;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Tables;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * S8 Audit notices received by the taxpayer (also shown to a consultant working for the client).
 * Read-only: the notice text exactly as issued, plus a PDF download.
 */
public class AuditNoticesScreen extends BaseScreen {

    private final AuditNoticeController controller;
    private final TableView<AuditNotice> table = Tables.table();
    private final VBox viewer = new VBox(12);

    public AuditNoticesScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new AuditNoticeController(ctx);
        table.getColumns().add(Tables.text("Notice ID", AuditNotice::getNoticeId));
        table.getColumns().add(Tables.node("Section", n -> new StatusPill(n.getSectionCode().label(), Variant.DANGER)));
        table.getColumns().add(Tables.text("Tax year", n -> "TY" + n.getTaxYear()));
        table.getColumns().add(Tables.text("Respond by", n -> Dates.format(n.getResponseDeadline())));
        table.getColumns().add(Tables.text("Issued", n -> Dates.format(n.getIssuedDate())));
        table.setPrefHeight(220);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                showNotice(n);
            }
        });
    }

    @Override
    public String getTitle() {
        return "Audit Notices";
    }

    @Override
    public String getBreadcrumb() {
        return "Notices from FBR";
    }

    @Override
    public void onShow() {
        loading.show();
        Async.run(controller::listNoticesForTaxpayer, (Result<List<AuditNotice>> r) -> {
            loading.hide();
            if (!r.isOk()) {
                showLoadError(r);
                return;
            }
            SectionHeader header = new SectionHeader("Audit notices",
                    "Notices issued to you under Section 177 (audit) or Section 122 (amendment of assessment).");
            if (r.getValue().isEmpty()) {
                Card card = new Card();
                card.getBody().getChildren().add(new EmptyState("fas-bell", "No audit notices",
                        "You have not received any notices from FBR."));
                page.getChildren().setAll(header, card);
                return;
            }
            Card list = new Card("Received notices");
            list.getBody().getChildren().add(table);
            table.getItems().setAll(r.getValue());
            page.getChildren().setAll(header, list, viewer);
            table.getSelectionModel().select(0);
        });
    }

    private void showNotice(AuditNotice n) {
        Card card = new Card(n.getSectionCode().label() + " — " + n.getSectionCode().title());
        card.addTitleAction(new StatusPill("Respond by " + Dates.format(n.getResponseDeadline()), Variant.WARNING));
        Label text = new Label(n.render());
        text.setWrapText(true);
        VBox paper = new VBox(text);
        paper.getStyleClass().add("paper");
        SecondaryButton pdf = new SecondaryButton("Download PDF", "fas-download");
        pdf.setOnAction(e -> Async.run(() -> controller.exportNotice(n.getNoticeId()), res -> PdfSaver.save(res, pdf)));
        SecondaryButton print = new SecondaryButton("Print", "fas-print");
        print.setOnAction(e -> PdfSaver.print(paper));
        card.getBody().getChildren().addAll(paper, new javafx.scene.layout.HBox(10, pdf, print));
        viewer.getChildren().setAll(card);
    }
}
