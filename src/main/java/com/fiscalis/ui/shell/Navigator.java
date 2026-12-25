package com.fiscalis.ui.shell;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Keeps screenId -> how to build that screen, and shows screens in the ContentHost.
 * A new Screen (and so new controllers) is built on every visit.
 */
public class Navigator {

    public static final String DASHBOARD = "DASHBOARD";
    public static final String FORM_114 = "FORM_114";
    public static final String FORM_116 = "FORM_116";
    public static final String SUBMIT = "SUBMIT";
    public static final String PSID = "PSID";
    public static final String NOTICES = "NOTICES";
    public static final String REGISTER_NTN = "REGISTER_NTN";
    public static final String CLIENTS = "CLIENTS";
    public static final String AUDIT_CENTER = "AUDIT_CENTER";
    public static final String NOTICES_ISSUED = "NOTICES_ISSUED";

    private final Map<String, Supplier<Screen>> screens = new HashMap<>();
    private final ContentHost host;
    private Consumer<String> onNavigated;
    private Screen current;
    private String currentId;

    public Navigator(ContentHost host) {
        this.host = host;
    }

    public void register(String id, Supplier<Screen> factory) {
        screens.put(id, factory);
    }

    public void onNavigated(Consumer<String> listener) {
        this.onNavigated = listener;
    }

    /** Shows a screen, first asking the current one whether it may be left. */
    public void show(String id) {
        show(id, () -> { });
    }

    /** Apply a context change only after Save or Discard has completed. */
    public void show(String id, Runnable beforeOpen) {
        if (!screens.containsKey(id)) return;
        leave(() -> {
            beforeOpen.run();
            open(id);
        });
    }

    /** Used for both navigation and explicit sign-out. */
    public void leave(Runnable proceed) {
        Screen leaving = current;
        Runnable ifStillCurrent = () -> {
            if (current == leaving) proceed.run();
        };
        if (leaving == null || leaving.confirmLeave(ifStillCurrent)) {
            ifStillCurrent.run();
        }
    }

    private void open(String id) {
        Supplier<Screen> factory = screens.get(id);
        if (factory == null) {
            return;
        }
        current = factory.get();
        currentId = id;
        host.setContent(current.getView());
        if (onNavigated != null) {
            onNavigated.accept(id);
        }
        current.onShow();
    }

    /** Reloads the current screen (tax year changed, client changed). */
    public void refreshCurrent() {
        if (currentId != null) {
            show(currentId);
        }
    }

    public Screen current() {
        return current;
    }

    public String currentId() {
        return currentId;
    }
}
