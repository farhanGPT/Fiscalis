package com.fiscalis.app;

import com.fiscalis.domain.Session;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.components.Modal;
import com.fiscalis.ui.components.Toast;
import com.fiscalis.ui.components.UiRoot;
import com.fiscalis.ui.components.Variant;
import com.fiscalis.ui.screens.InfoScreen;
import com.fiscalis.ui.screens.LoginScreen;
import com.fiscalis.ui.screens.RoleSelectScreen;
import com.fiscalis.ui.screens.SplashScreen;
import com.fiscalis.ui.screens.StartupScreen;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.SessionWatchdog;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.InputStream;
import java.time.Duration;

/**
 * JavaFX application: one window whose root has three layers (content, modal, toast).
 * Flow: splash (page 1) -> role choice (page 2) -> sign in / sign up (page 3) -> the app.
 * The database is prepared off the FX thread while the splash is already on screen.
 */
public class FiscalisApp extends Application {

    private final StackPane contentLayer = new StackPane();
    private final StackPane modalLayer = new StackPane();
    private final StackPane toastLayer = new StackPane();
    private AppContext ctx;
    private Scene scene;
    private SessionWatchdog watchdog;

    @Override
    public void start(Stage stage) {
        loadFonts();
        modalLayer.setMouseTransparent(true);
        toastLayer.setPickOnBounds(false);
        UiRoot.init(modalLayer, toastLayer);
        StackPane root = new StackPane(contentLayer, modalLayer, toastLayer);

        scene = new Scene(root, 1366, 820);
        scene.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE && Modal.isOpen()) {
                Modal.close();
            }
        });
        Integer testTimeout = Integer.getInteger("fiscalis.sessionTimeoutSeconds");
        if (testTimeout != null) {
            Session.setTimeout(Duration.ofSeconds(testTimeout));
        }

        stage.setTitle("Fiscalis");
        stage.setMinWidth(1180);
        stage.setMinHeight(760);
        stage.setScene(scene);
        stage.show();
        prepareDatabase();
    }

    private void prepareDatabase() {
        SplashScreen splash = new SplashScreen(this::showRoles, kind -> show(new InfoScreen(kind, this::showSplash)));
        show(splash);
        Async.run(() -> {
            try {
                ctx = new AppContext();
                ctx.initializeDatabase();
                return null;
            } catch (RuntimeException e) {
                return e.getMessage() == null ? e.toString() : e.getMessage();
            }
        }, (String error) -> {
            if (error == null) {
                splash.setReady(true);
            } else {
                System.err.println("Startup failed: " + error);
                show(StartupScreen.error(error, this::prepareDatabase));
            }
        });
    }

    /** Back from the role page: the first page again (the database is already ready). */
    private void showSplash() {
        SplashScreen splash = new SplashScreen(this::showRoles, kind -> show(new InfoScreen(kind, this::showSplash)));
        splash.setReady(true);
        show(splash);
    }

    /** Page 2: the three roles plus Privacy Policy / Help / Contact Us. */
    private void showRoles() {
        show(new RoleSelectScreen(this::showAuth, this::showInfo, this::showSplash));
    }

    /** Page 3: sign in or create an account for the chosen role. */
    private void showAuth(UserRole role) {
        show(new LoginScreen(ctx, role, session -> showShell(), this::showRoles));
    }

    private void showInfo(InfoScreen.Kind kind) {
        show(new InfoScreen(kind, this::showRoles));
    }

    private void showShell() {
        AppShell shell = new AppShell(ctx, this::signOut);
        show(shell);
        watchdog = new SessionWatchdog(scene, ctx.getCurrentSession(), this::sessionExpired);
        watchdog.start();
    }

    private void signOut() {
        stopWatchdog();
        Modal.close();
        ctx.logout();
        showRoles();
        Toast.show("You have been signed out", Variant.INFO);
    }

    private void sessionExpired() {
        stopWatchdog();
        Modal.close();
        ctx.logout();
        showRoles();
        Toast.show("Session expired after inactivity. Please sign in again.", Variant.WARNING);
    }

    private void stopWatchdog() {
        if (watchdog != null) {
            watchdog.stop();
            watchdog = null;
        }
    }

    private void show(Node node) {
        contentLayer.getChildren().setAll(node);
    }

    /** Uses Inter if the font files were added to resources/fonts; otherwise the CSS fallbacks apply. */
    private void loadFonts() {
        for (String name : new String[] {"/fonts/Inter-Regular.ttf", "/fonts/Inter-SemiBold.ttf"}) {
            InputStream in = getClass().getResourceAsStream(name);
            if (in != null) {
                Font.loadFont(in, 14);
            }
        }
    }
}
