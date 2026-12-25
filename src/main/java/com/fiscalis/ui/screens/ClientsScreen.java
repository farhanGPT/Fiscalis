package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.domain.Session;

import com.fiscalis.controller.ClientPortfolioController;
import com.fiscalis.controller.view.ClientRow;
import com.fiscalis.controller.view.MaskedClient;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.ConsultantClient;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.ConfirmDialog;
import com.fiscalis.ui.components.EmptyState;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.Modal;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SearchField;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatCard;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Tables;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.util.Result;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/** S9 Firm dashboard for a consultant (UC10): the client list, add / open / remove a client. */
public class ClientsScreen extends BaseScreen {

    private final ClientPortfolioController controller;
    private final ObservableList<ClientRow> rows = FXCollections.observableArrayList();
    private final FilteredList<ClientRow> filtered = new FilteredList<>(rows, r -> true);
    private final TableView<ClientRow> table = Tables.table();
    private final StatCard total = new StatCard("fas-users", "TOTAL CLIENTS", Variant.INFO);
    private final StatCard audit = new StatCard("fas-gavel", "RETURNS UNDER AUDIT", Variant.WARNING);
    private final StatCard notStarted = new StatCard("fas-hourglass-half", "NOT STARTED THIS YEAR", Variant.NEUTRAL);

    public ClientsScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new ClientPortfolioController(ctx);
        table.getColumns().add(Tables.text("Name", ClientRow::name));
        table.getColumns().add(Tables.text("NTN", r -> r.ntn() == null ? "-" : r.ntn()));
        table.getColumns().add(Tables.text("CNIC", ClientRow::maskedCnic));
        table.getColumns().add(Tables.node("ATL", r -> new StatusPill(r.atlStatus().label(),
                r.atlStatus() == AtlStatus.FILER ? Variant.SUCCESS : Variant.WARNING)));
        table.getColumns().add(Tables.node("TY status", r -> new StatusPill(r.returnStatusForSelectedYear(),
                StatusPill.forState(r.returnStatusForSelectedYear()))));
        table.getColumns().add(Tables.node("Actions", this::actions));
        SortedList<ClientRow> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPrefHeight(320);
        table.setPlaceholder(new EmptyState("fas-users", "No clients", "Add a client with their CNIC or NTN."));
    }

    @Override
    public String getTitle() {
        return "Firm Dashboard";
    }

    @Override
    public String getBreadcrumb() {
        return "Your clients · TY" + year();
    }

    private boolean isCurrent() {
        return getView().getScene() != null && ctx.getCurrentSession() == shell.getSession();
    }

    @Override
    public void onShow() {
        loading.show();
        Async.run(controller::openClients, (Result<List<ClientRow>> r) -> {
            loading.hide();
            if (!isCurrent()) return;
            if (!r.isOk()) {
                showLoadError(r);
                return;
            }
            render(r.getValue());
        });
    }

    private void render(List<ClientRow> list) {
        SectionHeader header = new SectionHeader("Client portfolio",
                "Tax year " + year() + "   /   Select a client to prepare a return on their behalf.");
        header.showWorkspace(com.fiscalis.domain.UserRole.CONSULTANT);
        PrimaryButton add = new PrimaryButton("Add Client", "fas-plus");
        add.setOnAction(e -> openAddDialog());
        header.addAction(add);

        rows.setAll(list);
        filtered.setPredicate(r -> true);      // the search box is rebuilt empty, so show everyone again
        int underAudit = 0;
        int none = 0;
        for (ClientRow r : list) {
            String state = r.returnStatusForSelectedYear();
            if (underReview(state)) {
                underAudit++;
            }
            if (state.equals("Not started")) {
                none++;
            }
        }
        total.setValue(String.valueOf(list.size()));
        audit.setValue(String.valueOf(underAudit));
        notStarted.setValue(String.valueOf(none));
        notStarted.setCaption("Tax year " + year());

        GridPane stats = new GridPane();
        stats.getStyleClass().add("ledger-stats");
        StatCard[] cards = {total, audit, notStarted};
        for (int i = 0; i < cards.length; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(100.0 / cards.length);
            stats.getColumnConstraints().add(c);
            stats.add(cards[i], i, 0);
        }

        SearchField search = new SearchField("Search by name, NTN or CNIC");
        search.setPrefWidth(360);
        search.setMaxWidth(380);
        ToggleGroup scope = new ToggleGroup();
        HBox tabs = new HBox(22);
        for (String state : List.of("All clients", "Not started", "Under audit")) {
            RadioButton tab = new RadioButton(state);
            tab.getStyleClass().add("filing-tab");
            tab.setToggleGroup(scope);
            tabs.getChildren().add(tab);
        }
        scope.getToggles().getFirst().setSelected(true);
        scope.selectedToggleProperty().addListener((o, old, selected) -> {
            if (selected != null) filter(search.getText(), ((RadioButton) selected).getText());
        });
        search.onTyping(text -> filter(text, ((RadioButton) scope.getSelectedToggle()).getText()));
        Card card = new Card("Clients");
        card.addTitleAction(search);
        card.getBody().getChildren().addAll(tabs, table);
        page.getChildren().setAll(header, stats, card);
    }

    private static boolean underReview(String state) {
        return "Under Audit".equals(state) || "Notice Issued".equals(state);
    }

    private void filter(String text, String scope) {
        String q = text == null ? "" : text.trim().toLowerCase();
        filtered.setPredicate(r -> {
            String status = r.returnStatusForSelectedYear();
            boolean matches = switch (scope) {
                case "Under audit" -> underReview(status);
                case "Not started" -> "Not started".equals(status);
                default -> true;
            };
            return matches && (q.isEmpty() || r.name().toLowerCase().contains(q)
                    || (r.ntn() != null && r.ntn().contains(q)) || r.maskedCnic().contains(q));
        });
    }

    private HBox actions(ClientRow r) {
        PrimaryButton open = new PrimaryButton("Open");
        open.getStyleClass().add("btn-small");
        open.setOnAction(e -> openClient(r));
        GhostButton remove = new GhostButton("Remove").danger();
        remove.setOnAction(e -> confirmRemove(r));
        HBox box = new HBox(6, open, remove);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private void openClient(ClientRow r) {
        loading.show();
        Async.run(() -> controller.openClient(r.clientId()), (Result<Session> res) -> {
            loading.hide();
            if (!isCurrent()) return;
            if (res.isOk()) {
                Toast.show("Working as " + r.name(), Variant.INFO);
                shell.clientOpened();
            } else {
                Toast.show(res.getMessage(), Variant.DANGER);
            }
        });
    }

    /** UC10 7a: extra warning when the client still has Draft or Submitted returns. */
    private void confirmRemove(ClientRow r) {
        Async.run(() -> controller.clientHasOpenReturns(r.clientId()), (Boolean open) -> {
            if (!isCurrent()) return;
            String message = "Remove " + r.name() + " from your clients? Only the link is removed; their account "
                    + "and returns stay.";
            if (open) {
                message += "\n\nWarning: this client has Draft or Submitted returns you may still be handling.";
            }
            ConfirmDialog.ask("Remove client?", message, "Remove", true,
                    () -> Async.run(() -> controller.removeClient(r.clientId(), true), (Result<Void> res) -> {
                        if (!isCurrent()) return;
                        if (res.isOk()) {
                            Toast.show(r.name() + " removed", Variant.SUCCESS);
                            onShow();
                        } else {
                            Toast.show(res.getMessage(), Variant.DANGER);
                        }
                    }));
        });
    }

    // ------------------------------------------------------------------ add client dialog

    private void openAddDialog() {
        Label title = new Label("Add client");
        title.getStyleClass().add("modal-title");
        TextField key = new TextField();
        key.setPromptText("35202-1234567-1 or 1234567-8");
        FormRow row = new FormRow("CNIC or NTN", key);
        PrimaryButton find = new PrimaryButton("Find", "fas-search");
        find.setDefaultButton(true);
        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> Modal.close());
        find.setOnAction(e -> {
            row.clearError();
            find.setLoading(true);
            String text = key.getText();
            Async.run(() -> controller.addClient(text), (Result<MaskedClient> r) -> {
                if (find.getScene() == null) return;
                find.setLoading(false);
                if (r.isOk()) {
                    showConfirmStep(r.getValue());
                } else {
                    row.setError(r.getMessage());
                }
            });
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, spacer, cancel, find);
        Modal.show(new VBox(14, title, row, buttons), 480, null);
        key.requestFocus();
    }

    private void showConfirmStep(MaskedClient c) {
        Label title = new Label("Confirm client");
        title.getStyleClass().add("modal-title");
        Label name = new Label(c.name());
        name.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label details = new Label("CNIC " + c.partlyMaskedCnic() + (c.ntn() == null ? "  ·  no NTN yet" : "  ·  NTN " + c.ntn()));
        details.getStyleClass().add("muted-14");
        HBox person = new HBox(12, Icons.of("fas-user", 28, "icon-success"), new VBox(2, name, details));
        person.setAlignment(Pos.CENTER_LEFT);
        Card card = new Card();
        card.getBody().getChildren().add(person);

        CheckBox authorised = new CheckBox("I confirm I am authorised to act for this taxpayer");
        authorised.setWrapText(true);
        PrimaryButton confirm = new PrimaryButton("Confirm");
        confirm.setDisable(true);
        authorised.selectedProperty().addListener((o, was, now) -> confirm.setDisable(!now));
        confirm.setOnAction(e -> {
            confirm.setLoading(true);
            Async.run(() -> controller.confirmClient(true), (Result<ConsultantClient> r) -> {
                if (confirm.getScene() == null) return;
                confirm.setLoading(false);
                if (r.isOk()) {
                    Modal.close();
                    Toast.show(c.name() + " added to your clients", Variant.SUCCESS);
                    onShow();
                } else {
                    Toast.show(r.getMessage(), Variant.DANGER);
                }
            });
        });
        SecondaryButton cancel = new SecondaryButton("Cancel");
        cancel.setOnAction(e -> {
            controller.confirmClient(false);
            Modal.close();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, spacer, cancel, confirm);
        Modal.show(new VBox(14, title, card, authorised, buttons), 480, null);
    }
}
