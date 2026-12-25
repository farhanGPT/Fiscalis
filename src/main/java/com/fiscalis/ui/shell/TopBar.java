package com.fiscalis.ui.shell;

import com.fiscalis.domain.AtlStatus;
import com.fiscalis.ui.components.Brand;
import com.fiscalis.ui.components.StatusPill;
import com.fiscalis.ui.components.Variant;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.IntConsumer;

/** Bar above the content: page title, tax year, NTN badge, ATL pill, the Fiscalis wordmark and the profile menu. */
public class TopBar extends HBox {

    private final Label title = new Label();
    private final Label breadcrumb = new Label();
    private final ComboBox<Integer> yearBox = new ComboBox<>();
    private final StatusPill ntnPill = new StatusPill("", Variant.NEUTRAL);
    private final StatusPill atlPill = new StatusPill("", Variant.NEUTRAL);
    private final Label officerInfo = new Label();
    private final MenuItem registerNtn = new MenuItem("Register NTN");
    private boolean updatingYears;

    public TopBar(String displayName, Runnable onRegisterNtn, Runnable onSignOut, IntConsumer onYearChanged) {
        getStyleClass().add("top-bar");
        title.getStyleClass().add("top-title");
        breadcrumb.getStyleClass().add("breadcrumb");
        VBox titles = new VBox(1, title, breadcrumb);
        titles.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        yearBox.getStyleClass().add("year-combo");
        yearBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Integer y) { return y == null ? "" : "Tax year " + y; }
            @Override public Integer fromString(String s) { return null; }
        });
        yearBox.valueProperty().addListener((obs, o, n) -> {
            if (n != null && !updatingYears && !n.equals(o)) {
                onYearChanged.accept(n);
            }
        });

        officerInfo.getStyleClass().add("muted");
        StackPane avatar = new StackPane(new Label(Sidebar.initials(displayName)));
        avatar.getStyleClass().add("avatar");
        MenuButton profile = new MenuButton();
        profile.setGraphic(avatar);
        profile.setAccessibleText("Account menu");
        profile.setId("account-menu");
        MenuItem signOut = new MenuItem("Sign out");
        registerNtn.setOnAction(e -> onRegisterNtn.run());
        signOut.setOnAction(e -> onSignOut.run());
        MenuItem who = new MenuItem(displayName);
        who.setDisable(true);
        profile.getItems().addAll(who, registerNtn, signOut);

        getChildren().addAll(titles, spacer, yearBox, ntnPill, atlPill, officerInfo, Brand.wordmark(22), profile);
        showTaxpayerBadges(null, null, false);
    }

    public void setTitle(String text, String crumb) {
        title.setText(text);
        breadcrumb.setText(crumb == null ? "" : crumb);
    }

    public void selectYear(int year) {
        updatingYears = true;
        yearBox.setValue(year);
        updatingYears = false;
    }

    public void setYears(List<Integer> years, int selected) {
        updatingYears = true;
        yearBox.getItems().setAll(years);
        yearBox.setValue(selected);
        updatingYears = false;
    }

    /** NTN badge + ATL pill for a taxpayer (or the open client). visible=false hides both. */
    public void showTaxpayerBadges(String ntn, AtlStatus atl, boolean visible) {
        ntnPill.setVisible(visible);
        ntnPill.setManaged(visible);
        atlPill.setVisible(visible);
        atlPill.setManaged(visible);
        registerNtn.setVisible(visible);
        if (!visible) {
            return;
        }
        if (ntn == null) {
            ntnPill.set("No NTN", Variant.WARNING);
        } else {
            ntnPill.set("NTN " + ntn, Variant.NEUTRAL);
        }
        if (atl == AtlStatus.FILER) {
            atlPill.set("ATL: Filer", Variant.SUCCESS);
        } else {
            atlPill.set("ATL: Non-Filer", Variant.WARNING);
        }
    }

    public void showOfficer(String code, String designation) {
        officerInfo.setText(code + "  ·  " + designation);
        showTaxpayerBadges(null, null, false);
    }
}
