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

/** S12 Notices issued by the signed-in officer (read-only list + viewer). */
public class NoticesIssuedScreen extends BaseScreen {

    private final AuditNoticeController controller;
    private final TableView<AuditNotice> table = Tables.table();
    private final VBox viewer = new VBox();

    public NoticesIssuedScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new AuditNoticeController(ctx);
        table.getColumns().add(Tables.text("Notice ID", AuditNotice::getNoticeId));
        table.getColumns().add(Tables.node("Section", n -> new StatusPill(n.getSectionCode().label(), Variant.DANGER)));
        table.getColumns().add(Tables.text("Taxpayer", AuditNotice::getTaxpayerName));
        table.getColumns().add(Tables.text("NTN", AuditNotice::getNtn));
        table.getColumns().add(Tables.text("Tax year", n -> "TY" + n.getTaxYear()));
        table.getColumns().add(Tables.text("Respond by", n -> Dates.format(n.getResponseDeadline())));
        table.setPrefHeight(260);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                show(n);
            }
        });
    }

    @Override
    public String getTitle() {
        return "Notices Issued";
    }

    @Override
    public void onShow() {
        loading.show();
        Async.run(controller::listNoticesIssued, (Result<List<AuditNotice>> r) -> {
            loading.hide();
            if (!r.isOk()) {
                showLoadError(r);
                return;
            }
            SectionHeader header = new SectionHeader("Notices issued", "Every notice you have issued. Notices cannot be edited.");
            if (r.getValue().isEmpty()) {
                Card c = new Card();
                c.getBody().getChildren().add(new EmptyState("fas-file-alt", "No notices yet",
                        "Flag a return in the Audit Center, then issue a notice."));
                page.getChildren().setAll(header, c);
                return;
            }
            Card list = new Card("Issued notices");
            list.getBody().getChildren().add(table);
            table.getItems().setAll(r.getValue());
            page.getChildren().setAll(header, list, viewer);
            table.getSelectionModel().select(0);
        });
    }

    private void show(AuditNotice n) {
        Card card = new Card(n.getNoticeId());
        Label text = new Label(n.render());
        text.setWrapText(true);
        VBox paper = new VBox(text);
        paper.getStyleClass().add("paper");
        SecondaryButton pdf = new SecondaryButton("Export PDF", "fas-download");
        pdf.setOnAction(e -> Async.run(() -> controller.exportNotice(n.getNoticeId()), res -> PdfSaver.save(res, pdf)));
        card.getBody().getChildren().addAll(paper, pdf);
        viewer.getChildren().setAll(card);
    }
}
