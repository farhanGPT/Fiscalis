package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.NtnRegistrationController;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Card;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.SecondaryButton;
import com.fiscalis.ui.components.SectionHeader;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Navigator;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** S3 Register NTN (UC2). Reached from the profile menu; for a consultant only with a client open. */
public class RegisterNtnScreen extends BaseScreen {

    private final NtnRegistrationController controller;
    private final ComboBox<TaxpayerCategory> category = new ComboBox<>();
    private final TextField address = new TextField();
    private final TextField mobile = new TextField();
    private FormRow categoryRow;
    private FormRow addressRow;
    private FormRow mobileRow;

    public RegisterNtnScreen(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        controller = new NtnRegistrationController(ctx);
    }

    @Override
    public String getTitle() {
        return "Register NTN";
    }

    @Override
    public String getBreadcrumb() {
        return "National Tax Number registration";
    }

    @Override
    public void onShow() {
        loading.show();
        Async.run(controller::selectRegisterNtn, (Result<Taxpayer> r) -> {
            loading.hide();
            if (!r.isOk()) {
                showLoadError(r);
            } else if (r.getValue().hasNtn()) {
                showExisting(r.getValue().getNtn());
            } else {
                showForm(r.getValue());
            }
        });
    }

    private void showForm(Taxpayer t) {
        SectionHeader header = new SectionHeader("Register for an NTN",
                "Your National Tax Number lets you file returns and join the Active Taxpayer List.");

        TextField cnic = readOnly(formatCnic(t.getCnic()));
        TextField name = readOnly(t.getFullName());
        TextField email = readOnly(t.getEmail());
        category.getItems().setAll(TaxpayerCategory.values());
        category.setPromptText("Choose a category");
        category.setMaxWidth(Double.MAX_VALUE);
        address.setPromptText("House, street, city");
        mobile.setPromptText("03001234567");

        categoryRow = new FormRow("Taxpayer category", category,
                "This chooses how your tax is calculated (salaried slabs, business slabs or export rate).");
        addressRow = new FormRow("Address", address);
        mobileRow = new FormRow("Mobile", mobile);

        GridPane grid = new GridPane();
        grid.setHgap(24);
        grid.setVgap(16);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);
        grid.add(new FormRow("CNIC", cnic), 0, 0);
        grid.add(new FormRow("Full name", name), 1, 0);
        grid.add(new FormRow("Email", email), 0, 1);
        grid.add(categoryRow, 1, 1);
        grid.add(addressRow, 0, 2);
        grid.add(mobileRow, 1, 2);

        PrimaryButton submit = new PrimaryButton("Submit", "fas-paper-plane");
        submit.setOnAction(e -> submit(submit));
        HBox actions = new HBox(submit);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Card card = new Card("Registration details");
        card.getBody().getChildren().addAll(grid, actions);
        card.setMaxWidth(900);
        page.getChildren().setAll(header, card);
    }

    private void submit(PrimaryButton submit) {
        categoryRow.clearError();
        addressRow.clearError();
        mobileRow.clearError();
        submit.setLoading(true);
        TaxpayerCategory c = category.getValue();
        String a = address.getText();
        String m = mobile.getText();
        Async.run(() -> controller.submitRegistration(c, a, m), (Result<String> r) -> {
            submit.setLoading(false);
            if (r.isOk()) {
                showSuccess(r.getValue());
                shell.refreshIdentity();
                Toast.show("NTN registered: " + r.getValue(), Variant.SUCCESS);
                return;
            }
            switch (r.getCode()) {
                case "INVALID_FIELDS":
                    for (String error : r.getErrors()) {
                        markField(error);
                    }
                    break;
                case "NTN_EXISTS":
                    showExisting(r.getValue());
                    break;
                case "SAVE_FAILED":
                    Toast.show("Could not save. Press Submit to retry.", Variant.DANGER);
                    break;
                default:
                    Toast.show(r.getMessage(), Variant.DANGER);
                    break;
            }
        });
    }

    /** Errors look like "mobile: message"; the prefix says which field to mark. */
    private void markField(String error) {
        String message = error.substring(error.indexOf(':') + 1).trim();
        if (error.startsWith("category")) {
            categoryRow.setError(message);
        } else if (error.startsWith("address")) {
            addressRow.setError(message);
        } else if (error.startsWith("mobile")) {
            mobileRow.setError(message);
        }
    }

    private void showExisting(String ntn) {
        Card card = new Card();
        card.getStyleClass().add("celebrate");
        Label title = new Label("You already have an NTN");
        title.getStyleClass().add("card-title");
        Label number = new Label(ntn);
        number.getStyleClass().add("psid-number");
        SecondaryButton back = new SecondaryButton("Back to dashboard");
        back.setOnAction(e -> shell.navigate(Navigator.DASHBOARD));
        card.getBody().getChildren().addAll(Icons.of("fas-id-card", 36, "icon-success"), title, number, back);
        card.setMaxWidth(560);
        page.getChildren().setAll(new SectionHeader("Register NTN", ""), card);
    }

    private void showSuccess(String ntn) {
        Card card = new Card();
        card.getStyleClass().add("celebrate");
        card.setAlignment(Pos.CENTER);
        Label title = new Label("NTN registered");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        Label number = new Label(ntn);
        number.getStyleClass().add("psid-number");
        number.setStyle("-fx-font-size: 40px;");
        Label note = new Label("You are registered as a Non-Filer until you submit your first return.");
        note.getStyleClass().add("muted-14");
        PrimaryButton start = new PrimaryButton("Start Form 114", "fas-file-invoice-dollar");
        start.setOnAction(e -> shell.navigate(Navigator.FORM_114));
        VBox body = new VBox(12, Icons.of("fas-check-circle", 48, "icon-success"), title, number,
                new StatusPill("ATL: Non-Filer", Variant.WARNING), note, start);
        body.setAlignment(Pos.CENTER);
        card.getBody().getChildren().add(body);
        card.setMaxWidth(620);
        page.getChildren().setAll(new SectionHeader("Register NTN", ""), card);
    }

    private static TextField readOnly(String value) {
        TextField f = new TextField(value);
        f.setEditable(false);
        f.setDisable(true);
        return f;
    }

    private static String formatCnic(String cnic) {
        if (cnic == null || cnic.length() != 13) {
            return cnic;
        }
        return cnic.substring(0, 5) + "-" + cnic.substring(5, 12) + "-" + cnic.substring(12);
    }
}
