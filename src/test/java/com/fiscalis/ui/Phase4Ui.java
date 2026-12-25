package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.Icons;
import com.fiscalis.ui.screens.LoginScreen;
import com.fiscalis.ui.shell.Navigator;
import javafx.application.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Phase 4 UI check: icon literals, login screen, each role's shell. */
public class Phase4Ui {

    public static void main(String[] args) throws IOException {
        checkIcons();
        UiDriver.startFx();
        AppContext ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        UiDriver d = new UiDriver(ctx, "docs/screenshots");

        d.fx(() -> d.content.getChildren().setAll(new LoginScreen(ctx, s -> { })));
        d.snap("p4-01-login-roles");
        d.fx(() -> { });
        d.click("Continue");   // disabled until a role is chosen -> reported, that's expected
        d.problems().clear();

        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.expectText("Hello, Ali");
        d.expectText("NTN 1234561-3");
        d.expectText("Form 116 Wealth");
        d.snap("p4-02-ali-dashboard");
        d.navigate(Navigator.FORM_114);
        d.snap("p4-03-placeholder");

        d.login(UserRole.TAXPAYER, "61101-3333333-3");
        d.expectText("ATL: Non-Filer");
        d.snap("p4-04-sara-dashboard");

        d.login(UserRole.TAXPAYER, "42101-4444444-4");
        d.expectText("No NTN");
        d.snap("p4-05-bilal-dashboard");

        d.login(UserRole.CONSULTANT, "35201-5555555-5");
        d.expectText("Firm Dashboard");
        d.snap("p4-06-hassan");

        d.login(UserRole.FBR_OFFICER, "61101-6666666-6");
        d.expectText("Audit Center");
        d.expectText("FBR-0042");
        d.snap("p4-07-imran");

        // session timeout: 3 s idle timeout, watchdog checks every 5 s when the property is set
        System.setProperty("fiscalis.sessionTimeoutSeconds", "3");
        com.fiscalis.domain.Session.setTimeout(java.time.Duration.ofSeconds(3));
        boolean[] expired = new boolean[1];
        d.fx(() -> new com.fiscalis.ui.shell.SessionWatchdog(d.scene, ctx.getCurrentSession(), () -> expired[0] = true).start());
        d.sleep(11000);
        System.out.println(expired[0] ? "ok  session timeout fired" : "!! session timeout did not fire");
        if (!expired[0]) {
            d.problems().add("session timeout");
        }

        System.out.println("PROBLEMS: " + d.problems());
        Platform.exit();
        System.exit(d.problems().isEmpty() ? 0 : 1);
    }

    /** Every "fas-..." / "far-..." literal in the UI code must exist in the icon pack. */
    private static void checkIcons() throws IOException {
        Pattern p = Pattern.compile("\"(fa[sr]-[a-z0-9-]+)\"");
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".java"))::iterator) {
                Matcher m = p.matcher(Files.readString(f));
                while (m.find()) {
                    if (!Icons.exists(m.group(1))) {
                        System.out.println("BAD ICON " + m.group(1) + " in " + f.getFileName());
                    }
                }
            }
        }
        System.out.println("icon check done");
    }
}
