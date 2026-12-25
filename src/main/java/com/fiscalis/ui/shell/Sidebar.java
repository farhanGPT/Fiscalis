package com.fiscalis.ui.shell;

import com.fiscalis.domain.Session;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.Icons;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.Map;

/**
 * Navigation dock along the bottom of the window (it replaced the left sidebar).
 * Items depend on the role (and, for a consultant, on an open client).
 */
public class Sidebar extends HBox {

    private final Map<String, Button> items = new HashMap<>();
    private final Navigator navigator;
    private final Runnable onSignOut;

    public Sidebar(Navigator navigator, Runnable onSignOut) {
        this.navigator = navigator;
        this.onSignOut = onSignOut;
        getStyleClass().add("dock");
    }

    public void rebuild(Session session) {
        getChildren().clear();
        items.clear();

        if (session.getRole() == UserRole.TAXPAYER) {
            addTaxpayerItems();
        } else if (session.getRole() == UserRole.CONSULTANT) {
            addItem(Navigator.CLIENTS, "fas-users", "Clients");
            if (session.isActingForClient()) {
                addDivider("CLIENT");
                addTaxpayerItems();
            }
        } else {
            addItem(Navigator.AUDIT_CENTER, "fas-gavel", "Audit Center");
            addItem(Navigator.NOTICES_ISSUED, "fas-file-alt", "Notices");
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button out = dockButton("fas-sign-out-alt", "Sign out", onSignOut);
        out.setId("sign-out");
        getChildren().addAll(spacer, out);
    }

    private void addTaxpayerItems() {
        addItem(Navigator.DASHBOARD, "fas-home", "Dashboard");
        addItem(Navigator.FORM_114, "fas-file-invoice-dollar", "Form 114");
        addItem(Navigator.FORM_116, "fas-balance-scale", "Form 116");
        addItem(Navigator.SUBMIT, "fas-paper-plane", "Submit");
        addItem(Navigator.PSID, "fas-receipt", "PSID");
        addItem(Navigator.NOTICES, "fas-bell", "Notices");
    }

    private void addDivider(String text) {
        Region line = new Region();
        line.getStyleClass().add("dock-divider");
        Label l = new Label(text);
        l.getStyleClass().add("dock-tag");
        VBox tag = new VBox(l);
        tag.setAlignment(Pos.CENTER);
        getChildren().addAll(line, tag);
    }

    private Button dockButton(String icon, String text, Runnable action) {
        Button button = new Button(text, Icons.of(icon, 18));
        button.getStyleClass().add("dock-item");
        button.setContentDisplay(ContentDisplay.TOP);
        button.setGraphicTextGap(5);
        button.setPickOnBounds(true);
        button.setOnAction(e -> action.run());
        return button;
    }

    private void addItem(String screenId, String icon, String text) {
        Button item = dockButton(icon, text, () -> navigator.show(screenId));
        items.put(screenId, item);
        getChildren().add(item);
    }

    /** Highlights the item of the shown screen. */
    public void select(String screenId) {
        for (Map.Entry<String, Button> e : items.entrySet()) {
            e.getValue().getStyleClass().remove("dock-item-selected");
            if (e.getKey().equals(screenId)) {
                e.getValue().getStyleClass().add("dock-item-selected");
            }
        }
    }

    public static String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }
}
