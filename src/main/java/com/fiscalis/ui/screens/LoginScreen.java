package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.LoginController;
import com.fiscalis.controller.SignUpController;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Banner;
import com.fiscalis.ui.components.FilingDesk;
import com.fiscalis.ui.components.TaxPoster;
import com.fiscalis.ui.components.FormRow;
import com.fiscalis.ui.components.GhostButton;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.components.PrimaryButton;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.util.Result;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Third page: sign in (UC1) or create an account for the role picked on the previous page.
 * Taxpayers and consultants can sign up; FBR officers only sign in. A new taxpayer has no NTN yet:
 * it is registered later with UC2 from the profile menu.
 */
public class LoginScreen extends StackPane {

    /** Demo hint on the sign-in page; set to "" to remove it. */
    public static final String DEMO_HINT =
            "Demo: Ali 35202-1111111-1 · Hassan 35201-5555555-5 · Imran 61101-6666666-6 · password Fiscalis@123";

    private final AppContext ctx;
    private final Consumer<Session> onLoggedIn;
    private final LoginController controller;
    private final SignUpController signUpController;
    private final UserRole role;
    private final ScrollPane scroll = new ScrollPane();
    private final VBox card = new VBox(14);

    /** Older entry point (tests): taxpayer sign-in without a Back button. */
    public LoginScreen(AppContext ctx, Consumer<Session> onLoggedIn) {
        this(ctx, UserRole.TAXPAYER, onLoggedIn, null);
    }

    public LoginScreen(AppContext ctx, UserRole role, Consumer<Session> onLoggedIn, Runnable onBack) {
        this.ctx = ctx;
        this.role = role;
        this.onLoggedIn = onLoggedIn;
        this.controller = new LoginController(ctx);
        this.signUpController = new SignUpController(ctx);
        controller.selectRole(role);
        getStyleClass().add("page-bg");

        TaxPoster poster = new TaxPoster();
        poster.showRole(role, !Boolean.getBoolean("fiscalis.reduceMotion"));
        card.getStyleClass().add("auth-card");
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        card.setMaxWidth(Double.MAX_VALUE);
        StackPane form = new StackPane(card);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new javafx.geometry.Insets(0, 0, 8, 0));
        scroll.setContent(form);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(650);
        scroll.getStyleClass().add("login-scroll");
        Label caption = new Label(switch (role) {
            case TAXPAYER -> "Returns, wealth statements and payments";
            case CONSULTANT -> "Client portfolio and tax filing";
            case FBR_OFFICER -> "Return review and audit notices";
        });
        caption.getStyleClass().add("desk-caption");
        getChildren().add(new FilingDesk(onBack, scroll, poster, new HBox(caption)));
        showSignIn(null);
    }

    private boolean canSignUp() {
        return role == UserRole.TAXPAYER || role == UserRole.CONSULTANT;
    }

    // ---------------------------------------------------------------- sign in

    private void showSignIn(String bannerMessage) {
        scroll.setVvalue(0);
        Label heading = new Label("Sign in");
        heading.getStyleClass().add("auth-heading");

        Banner banner = new Banner("fas-exclamation-circle", "", Variant.DANGER);
        banner.showIf(false);

        TextField cnic = new TextField();
        cnic.setPromptText("35202-1234567-1");
        addCnicDashes(cnic);
        FormRow cnicRow = new FormRow("CNIC", cnic);

        PasswordRow pw = new PasswordRow();
        FormRow pwRow = new FormRow("Password", pw.box);

        PrimaryButton login = new PrimaryButton("Sign in", "fas-lock");
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);
        login.setOnAction(e -> {
            cnicRow.clearError();
            banner.showIf(false);
            login.setLoading(true);
            String cnicText = cnic.getText();
            String password = pw.field.getText();
            Async.run(() -> controller.login(cnicText, password), (Result<Session> r) -> {
                login.setLoading(false);
                handleSignInResult(r, cnicRow, banner);
            });
        });

        card.getChildren().setAll(roleChip(), heading, banner, cnicRow, pwRow, login);
        if (canSignUp()) {
            Label q = new Label("New to Fiscalis?");
            q.getStyleClass().add("muted-14");
            GhostButton create = new GhostButton("Create an account", "fas-arrow-right");
            create.setOnAction(e -> showSignUp());
            HBox row = new HBox(6, q, create);
            row.getStyleClass().add("switch-row");
            card.getChildren().add(row);
        }
        Label hint = new Label(DEMO_HINT);
        hint.getStyleClass().add("demo-hint");
        hint.setWrapText(true);
        hint.setMaxWidth(390);
        hint.setMinHeight(Label.USE_PREF_SIZE);
        if (!DEMO_HINT.isBlank()) {
            javafx.scene.control.TitledPane demo = new javafx.scene.control.TitledPane("Demo accounts", hint);
            demo.setExpanded(false);
            demo.setAnimated(false);
            demo.getStyleClass().add("demo-accounts");
            card.getChildren().add(demo);
        }
        if (bannerMessage != null) {
            banner.setMessage(bannerMessage);
            banner.showIf(true);
        }
        cnic.requestFocus();
    }

    private void handleSignInResult(Result<Session> r, FormRow cnicRow, Banner banner) {
        if (r.isOk()) {
            onLoggedIn.accept(r.getValue());
            return;
        }
        switch (r.getCode()) {
            case "INVALID_CNIC":
                cnicRow.setError(r.getMessage());
                break;
            case "ROLE_MISMATCH":
                banner.setMessage(r.getMessage() + ". Go back and pick the right role.");
                banner.showIf(true);
                break;
            case "ACCOUNT_LOCKED":
                banner.setMessage("Account locked for 15 minutes");
                banner.showIf(true);
                break;
            case "INVALID_LOGIN":
                banner.setMessage("Invalid CNIC or password");
                banner.showIf(true);
                break;
            default:
                banner.setMessage(r.getMessage());
                banner.showIf(true);
                break;
        }
    }

    // ---------------------------------------------------------------- sign up

    private void showSignUp() {
        scroll.setVvalue(0);
        Label heading = new Label("Create account");
        heading.getStyleClass().add("auth-heading");

        Banner banner = new Banner("fas-exclamation-circle", "", Variant.DANGER);
        banner.showIf(false);

        Map<String, FormRow> rows = new HashMap<>();
        TextField name = new TextField();
        name.setPromptText("As on your CNIC");
        FormRow nameRow = new FormRow("Full name", name);
        rows.put("name", nameRow);

        TextField cnic = new TextField();
        cnic.setPromptText("35202-1234567-1");
        addCnicDashes(cnic);
        FormRow cnicRow = new FormRow("CNIC", cnic);
        rows.put("cnic", cnicRow);

        TextField email = new TextField();
        email.setPromptText("you@example.com");
        FormRow emailRow = new FormRow("E-mail", email);
        rows.put("email", emailRow);

        TextField firm = new TextField();
        firm.setPromptText("Your firm or practice name");
        FormRow firmRow = new FormRow("Firm name", firm);
        rows.put("firm", firmRow);

        PasswordRow pw = new PasswordRow();
        FormRow pwRow = new FormRow("Password", pw.box, "8+ characters, a letter and a digit");
        rows.put("password", pwRow);

        PasswordField confirm = new PasswordField();
        FormRow confirmRow = new FormRow("Confirm password", confirm);
        rows.put("confirm", confirmRow);

        PrimaryButton create = new PrimaryButton("Create account", "fas-check");
        create.setMaxWidth(Double.MAX_VALUE);
        create.setDefaultButton(true);
        create.setOnAction(e -> {
            for (FormRow fr : rows.values()) {
                fr.clearError();
            }
            banner.showIf(false);
            create.setLoading(true);
            String n = name.getText();
            String c = cnic.getText();
            String m = email.getText();
            String f = firm.getText();
            String p = pw.field.getText();
            String cf = confirm.getText();
            Async.run(() -> signUpController.signUp(role, n, c, m, f, p, cf), (Result<Session> r) -> {
                create.setLoading(false);
                handleSignUpResult(r, rows, banner);
            });
        });

        card.getChildren().setAll(roleChip(), heading, banner, pair(nameRow, cnicRow));
        if (role == UserRole.CONSULTANT) {
            card.getChildren().add(pair(emailRow, firmRow));
        } else {
            card.getChildren().add(emailRow);
        }
        Label later = new Label(role == UserRole.TAXPAYER
                ? "You can register your NTN later from the profile menu."
                : "You can add clients from the Firm Dashboard after signing in.");
        later.getStyleClass().add("field-help");
        later.setWrapText(true);
        card.getChildren().addAll(pair(pwRow, confirmRow), later, create);

        Label q = new Label("Already have an account?");
        q.getStyleClass().add("muted-14");
        GhostButton back = new GhostButton("Sign in", "fas-arrow-right");
        back.setOnAction(e -> showSignIn(null));
        HBox row = new HBox(6, q, back);
        row.getStyleClass().add("switch-row");
        card.getChildren().add(row);
        name.requestFocus();
    }

    private static HBox pair(FormRow first, FormRow second) {
        HBox fields = new HBox(14, first, second);
        for (FormRow field : new FormRow[]{first, second}) {
            field.setMinWidth(0);
            field.setPrefWidth(210);
            HBox.setHgrow(field, Priority.ALWAYS);
        }
        return fields;
    }

    private void handleSignUpResult(Result<Session> r, Map<String, FormRow> rows, Banner banner) {
        if (r.isOk()) {
            Toast.show("Account created. Welcome to Fiscalis!", Variant.SUCCESS);
            onLoggedIn.accept(r.getValue());
            return;
        }
        if ("INVALID_FIELDS".equals(r.getCode())) {
            for (String error : r.getErrors()) {
                int colon = error.indexOf(':');
                FormRow row = colon > 0 ? rows.get(error.substring(0, colon)) : null;
                if (row != null) {
                    row.setError(error.substring(colon + 1).trim());
                }
            }
            return;
        }
        if ("CNIC_EXISTS".equals(r.getCode())) {
            rows.get("cnic").setError(r.getMessage());
            return;
        }
        banner.setMessage(r.getMessage());
        banner.showIf(true);
    }

    // ---------------------------------------------------------------- shared bits

    private HBox roleChip() {
        Label chipText = new Label(role.label());
        HBox chip = new HBox(6, Icons.of("fas-check-circle", 13), chipText);
        chip.getStyleClass().add("role-chip");
        chip.getStyleClass().add(switch (role) {
            case TAXPAYER -> "role-blue";
            case CONSULTANT -> "role-red";
            case FBR_OFFICER -> "role-ink";
        });
        chip.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);
        HBox row = new HBox(chip);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Password field with a show / hide button. */
    private static final class PasswordRow {
        final PasswordField field = new PasswordField();
        final HBox box;

        PasswordRow() {
            TextField shown = new TextField();
            shown.textProperty().bindBidirectional(field.textProperty());
            shown.setVisible(false);
            GhostButton eye = new GhostButton("", "fas-eye").muted();
            eye.setFocusTraversable(false);
            eye.setOnAction(e -> {
                boolean show = !shown.isVisible();
                shown.setVisible(show);
                field.setVisible(!show);
                eye.setGraphic(Icons.of(show ? "fas-eye-slash" : "fas-eye", 13));
            });
            StackPane stack = new StackPane(field, shown);
            HBox.setHgrow(stack, Priority.ALWAYS);
            box = new HBox(4, stack, eye);
            box.setAlignment(Pos.CENTER_LEFT);
        }
    }

    /** Inserts the dashes of a CNIC (5-7-1) while typing; plain 13 digits also work. */
    private void addCnicDashes(TextField field) {
        field.textProperty().addListener((obs, oldText, newText) -> {
            String digits = newText.replaceAll("[^0-9]", "");
            if (digits.length() > 13) {
                digits = digits.substring(0, 13);
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i == 5 || i == 12) {
                    sb.append('-');
                }
                sb.append(digits.charAt(i));
            }
            String formatted = sb.toString();
            boolean deletingDash = oldText != null && newText.length() < oldText.length();
            if (!formatted.equals(newText) && !deletingDash) {
                field.setText(formatted);
                field.positionCaret(formatted.length());
            }
        });
    }
}
