package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.LoginController;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.UiRoot;
import com.fiscalis.ui.shell.AppShell;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Dev-only helper that drives the real JavaFX screens from code and saves PNG snapshots
 * (used to check the UI phases; not part of the app). Not a JUnit test.
 */
public class UiDriver {

    public final AppContext ctx;
    public final StackPane content = new StackPane();
    public final Scene scene;
    public AppShell shell;
    private final String outDir;
    private final List<String> problems = new ArrayList<>();

    public UiDriver(AppContext ctx, String outDir) {
        this.ctx = ctx;
        this.outDir = outDir;
        StackPane modal = new StackPane();
        StackPane toast = new StackPane();
        modal.setMouseTransparent(true);
        toast.setPickOnBounds(false);
        UiRoot.init(modal, toast);
        StackPane root = new StackPane(content, modal, toast);
        Scene[] holder = new Scene[1];
        fx(() -> {
            holder[0] = new Scene(root, 1366, 820);
            holder[0].getStylesheets().add(UiDriver.class.getResource("/css/theme.css").toExternalForm());
            Stage stage = new Stage();
            stage.setScene(holder[0]);
            stage.setTitle("Fiscalis UI driver");
            stage.show();
        });
        scene = holder[0];
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            problems.add(e.toString());
            e.printStackTrace();
        });
    }

    public static void startFx() {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(latch::countDown);
        await(latch);
    }

    public void fx(Runnable r) {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                r.run();
            } catch (RuntimeException e) {
                problems.add(e.toString());
                e.printStackTrace();
            } finally {
                latch.countDown();
            }
        });
        await(latch);
    }

    public <T> T fxGet(Supplier<T> s) {
        Object[] box = new Object[1];
        fx(() -> box[0] = s.get());
        @SuppressWarnings("unchecked")
        T value = (T) box[0];
        return value;
    }

    public void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void login(UserRole role, String cnic) {
        fx(() -> {
            LoginController c = new LoginController(ctx);
            c.selectRole(role);
            if (!c.login(cnic, "Fiscalis@123").isOk()) {
                throw new IllegalStateException("login failed " + cnic);
            }
            shell = new AppShell(ctx, () -> {
                ctx.logout();
                content.getChildren().clear();
                shell = null;
            });
            content.getChildren().setAll(shell);
        });
        sleep(1200);
    }

    public void navigate(String screenId) {
        fx(() -> shell.navigate(screenId));
        sleep(1200);
    }

    public void snap(String name) {
        sleep(300);
        fx(() -> {
            WritableImage img = scene.snapshot(null);
            int w = (int) img.getWidth();
            int h = (int) img.getHeight();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            PixelReader pr = img.getPixelReader();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    out.setRGB(x, y, pr.getArgb(x, y));
                }
            }
            try {
                ImageIO.write(out, "png", new File(outDir, name + ".png"));
            } catch (Exception e) {
                problems.add("snapshot " + name + ": " + e);
            }
        });
        System.out.println("snapshot " + name);
    }

    // ---------- finding and using controls by their visible text ----------

    public void click(String text) {
        boolean found = fxGet(() -> {
            ButtonBase b = findButton(scene.getRoot(), text);
            if (b == null || b.isDisabled()) {
                return false;
            }
            b.fire();
            return true;
        });
        if (!found) {
            problems.add("button not found/enabled: " + text);
            System.out.println("!! button not found or disabled: " + text);
        }
        sleep(700);
    }

    /** Clicks the n-th (0-based) button with this text. */
    public void clickNth(String text, int n) {
        fx(() -> {
            List<ButtonBase> all = new ArrayList<>();
            collectButtons(scene.getRoot(), text, all);
            if (n < all.size()) {
                all.get(n).fire();
            } else {
                problems.add("button #" + n + " not found: " + text);
            }
        });
        sleep(700);
    }

    /** Types into the n-th visible text field / area under the given root (0-based, document order). */
    public void type(int index, String value) {
        fx(() -> {
            List<TextInputControl> fields = new ArrayList<>();
            collectInputs(scene.getRoot(), fields);
            if (index < fields.size()) {
                fields.get(index).setText(value);
            } else {
                problems.add("input #" + index + " not found");
            }
        });
        sleep(500);
    }

    /** Types into the text field whose prompt text equals prompt. */
    public void typeByPrompt(String prompt, String value) {
        fx(() -> {
            List<TextInputControl> fields = new ArrayList<>();
            collectInputs(scene.getRoot(), fields);
            TextInputControl match = null;
            for (TextInputControl f : fields) {
                if (prompt.equals(f.getPromptText())) {
                    match = f;      // last match = top-most (a modal is drawn after the page)
                }
            }
            if (match == null) {
                problems.add("input with prompt not found: " + prompt);
            } else {
                match.setText(value);
            }
        });
        sleep(500);
    }

    /** Sets the text of the control inside the FormRow with this label (last match wins). */
    public void typeInRow(String label, String value) {
        fx(() -> {
            List<com.fiscalis.ui.components.FormRow> rows = new ArrayList<>();
            collectRows(scene.getRoot(), rows);
            com.fiscalis.ui.components.FormRow match = null;
            for (com.fiscalis.ui.components.FormRow r : rows) {
                Node first = r.getChildren().get(0);
                if (first instanceof Labeled && label.equals(((Labeled) first).getText())) {
                    match = r;
                }
            }
            if (match == null) {
                problems.add("row not found: " + label);
                return;
            }
            Node control = match.getControl();
            if (control instanceof TextInputControl) {
                ((TextInputControl) control).setText(value);
            } else {
                problems.add("row is not a text input: " + label);
            }
        });
        sleep(700);
    }

    /** Picks a ComboBox value inside the FormRow with this label. */
    @SuppressWarnings("unchecked")
    public void chooseInRow(String label, int itemIndex) {
        fx(() -> {
            List<com.fiscalis.ui.components.FormRow> rows = new ArrayList<>();
            collectRows(scene.getRoot(), rows);
            for (com.fiscalis.ui.components.FormRow r : rows) {
                Node first = r.getChildren().get(0);
                if (first instanceof Labeled && label.equals(((Labeled) first).getText())
                        && r.getControl() instanceof javafx.scene.control.ComboBox) {
                    javafx.scene.control.ComboBox<Object> box = (javafx.scene.control.ComboBox<Object>) r.getControl();
                    box.setValue(box.getItems().get(itemIndex));
                    return;
                }
            }
            problems.add("combo row not found: " + label);
        });
        sleep(400);
    }

    private static void collectRows(Node n, List<com.fiscalis.ui.components.FormRow> out) {
        if (!n.isVisible()) {
            return;
        }
        if (n instanceof com.fiscalis.ui.components.FormRow) {
            out.add((com.fiscalis.ui.components.FormRow) n);
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                collectRows(c, out);
            }
        }
    }

    /** Selects a row of the first visible TableView. */
    public void selectTableRow(int index) {
        fx(() -> {
            javafx.scene.control.TableView<?> t = (javafx.scene.control.TableView<?>) findTypeLast(scene.getRoot(),
                    javafx.scene.control.TableView.class);
            if (t == null) {
                problems.add("no table");
                return;
            }
            t.getSelectionModel().select(index);
        });
        sleep(500);
    }

    private static Node findTypeLast(Node n, Class<?> type) {
        Node found = null;
        if (!n.isVisible()) {
            return null;
        }
        if (type.isInstance(n)) {
            found = n;
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                Node f = findTypeLast(c, type);
                if (f != null) {
                    found = f;
                }
            }
        }
        return found;
    }

    /** Fires the n-th item of the first visible MenuButton. */
    public void menuItem(int index) {
        fx(() -> {
            javafx.scene.control.MenuButton mb = (javafx.scene.control.MenuButton) findTypeLast(scene.getRoot(),
                    javafx.scene.control.MenuButton.class);
            mb.getItems().get(index).fire();
        });
        sleep(600);
    }

    public void selectTab(int index) {
        fx(() -> ((javafx.scene.control.TabPane) findTypeLast(scene.getRoot(), javafx.scene.control.TabPane.class))
                .getSelectionModel().select(index));
        sleep(500);
    }

    public void pickDate(java.time.LocalDate date) {
        fx(() -> ((javafx.scene.control.DatePicker) findTypeLast(scene.getRoot(), javafx.scene.control.DatePicker.class))
                .setValue(date));
        sleep(300);
    }

    public void tickCheckBox() {
        fx(() -> ((javafx.scene.control.CheckBox) findTypeLast(scene.getRoot(), javafx.scene.control.CheckBox.class))
                .setSelected(true));
        sleep(300);
    }

    /** Fires the last visible button whose tooltip has this text (icon-only buttons). */
    public void clickByTooltip(String tooltip) {
        boolean ok = fxGet(() -> {
            List<ButtonBase> all = new ArrayList<>();
            collectAllButtons(scene.getRoot(), all);
            ButtonBase match = null;
            for (ButtonBase b : all) {
                if (b.getTooltip() != null && tooltip.equals(b.getTooltip().getText())) {
                    match = b;
                }
            }
            if (match == null || match.isDisabled()) {
                return false;
            }
            match.fire();
            return true;
        });
        if (!ok) {
            problems.add("tooltip button not found/enabled: " + tooltip);
        }
        sleep(700);
    }

    public boolean isButtonEnabled(String text) {
        return fxGet(() -> {
            ButtonBase b = findButton(scene.getRoot(), text);
            return b != null && !b.isDisabled();
        });
    }

    private static void collectAllButtons(Node n, List<ButtonBase> out) {
        if (!n.isVisible()) {
            return;
        }
        if (n instanceof ButtonBase) {
            out.add((ButtonBase) n);
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                collectAllButtons(c, out);
            }
        }
    }

    public void expectNoText(String fragment) {
        if (textVisible(fragment)) {
            problems.add("text should not be visible: " + fragment);
            System.out.println("!! unexpected text: " + fragment);
        } else {
            System.out.println("ok  absent: " + fragment);
        }
    }

    public void typePassword(String value) {
        javafx.scene.control.PasswordField pw =
                (javafx.scene.control.PasswordField) lookupFirst(javafx.scene.control.PasswordField.class);
        if (pw == null) {
            problems.add("no password field");
            return;
        }
        fx(() -> pw.setText(value));
    }

    public boolean textVisible(String fragment) {
        return fxGet(() -> containsText(scene.getRoot(), fragment));
    }

    public void expectText(String fragment) {
        if (!textVisible(fragment)) {
            problems.add("text not visible: " + fragment);
            System.out.println("!! missing text: " + fragment);
        } else {
            System.out.println("ok  text: " + fragment);
        }
    }

    public Node lookupFirst(Class<?> type) {
        return fxGet(() -> findType(scene.getRoot(), type));
    }

    private static Node findType(Node n, Class<?> type) {
        if (type.isInstance(n) && n.isVisible()) {
            return n;
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                Node f = findType(c, type);
                if (f != null) {
                    return f;
                }
            }
        }
        return null;
    }

    private static ButtonBase findButton(Node n, String text) {
        List<ButtonBase> all = new ArrayList<>();
        collectButtons(n, text, all);
        // last match = top-most (modals are added after the content)
        return all.isEmpty() ? null : all.get(all.size() - 1);
    }

    private static void collectButtons(Node n, String text, List<ButtonBase> out) {
        if (!n.isVisible()) {
            return;
        }
        if (n instanceof ButtonBase && text.equals(((ButtonBase) n).getText())) {
            out.add((ButtonBase) n);
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                collectButtons(c, text, out);
            }
        }
    }

    private static void collectInputs(Node n, List<TextInputControl> out) {
        if (!n.isVisible()) {
            return;
        }
        if (n instanceof TextInputControl) {
            out.add((TextInputControl) n);
            return;
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                collectInputs(c, out);
            }
        }
    }

    private static boolean containsText(Node n, String fragment) {
        if (!n.isVisible()) {
            return false;
        }
        if (n instanceof Labeled && ((Labeled) n).getText() != null && ((Labeled) n).getText().contains(fragment)) {
            return true;
        }
        if (n instanceof javafx.scene.text.Text && ((javafx.scene.text.Text) n).getText() != null
                && ((javafx.scene.text.Text) n).getText().contains(fragment)) {
            return true;
        }
        if (n instanceof TextInputControl && ((TextInputControl) n).getText() != null
                && ((TextInputControl) n).getText().contains(fragment)) {
            return true;
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                if (containsText(c, fragment)) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<String> problems() {
        return problems;
    }

    public static void await(CountDownLatch latch) {
        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
