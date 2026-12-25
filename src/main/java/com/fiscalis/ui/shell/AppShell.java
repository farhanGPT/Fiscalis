package com.fiscalis.ui.shell;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.ClientPortfolioController;
import com.fiscalis.controller.DashboardService;
import com.fiscalis.domain.FbrOfficer;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.components.Async;
import com.fiscalis.ui.screens.ScreenRegistry;
import com.fiscalis.util.Result;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Objects;

/**
 * Main window after login: top bar + "working as" banner (top), screens (centre), navigation dock (bottom).
 * Screens call back into the shell to navigate and to refresh the top bar.
 */
public class AppShell extends BorderPane {

    private final AppContext ctx;
    private final Session session;
    private final Navigator navigator;
    private final Sidebar sidebar;
    private final TopBar topBar;
    private final WorkingAsBanner workingAs;

    public AppShell(AppContext ctx, Runnable onSignOut) {
        this.ctx = ctx;
        this.session = ctx.getCurrentSession();
        ContentHost host = new ContentHost();
        navigator = new Navigator(host);
        Runnable signOut = () -> navigator.leave(() -> {
            if (ctx.getCurrentSession() == session) onSignOut.run();
        });
        sidebar = new Sidebar(navigator, signOut);
        topBar = new TopBar(session.getDisplayName(), () -> navigator.show(Navigator.REGISTER_NTN), signOut,
                this::changeYear);
        workingAs = new WorkingAsBanner(this::exitClient);

        navigator.onNavigated(id -> {
            sidebar.select(id);
            Screen s = navigator.current();
            topBar.setTitle(s.getTitle(), s.getBreadcrumb());
        });
        ScreenRegistry.registerAll(navigator, ctx, this);

        // the navigation dock runs along the bottom; the top bar sits above the content
        VBox centre = new VBox(topBar, workingAs, host);
        VBox.setVgrow(host, javafx.scene.layout.Priority.ALWAYS);
        setCenter(centre);
        setBottom(sidebar);
        sidebar.rebuild(session);
        loadYears();
        refreshIdentity();
        navigator.show(homeScreen());
    }

    /** First screen per role (the user's getDashboardName()). */
    private String homeScreen() {
        if (session.getRole() == UserRole.CONSULTANT) {
            return Navigator.CLIENTS;
        }
        if (session.getRole() == UserRole.FBR_OFFICER) {
            return Navigator.AUDIT_CENTER;
        }
        return Navigator.DASHBOARD;
    }

    private void loadYears() {
        DashboardService service = new DashboardService(ctx);
        Async.run(service::availableYears, (Result<List<Integer>> r) -> {
            if (r.isOk()) {
                topBar.setYears(r.getValue(), ctx.getSelectedTaxYear());
            }
        });
    }

    private void changeYear(int year) {
        // The combo has already changed. Restore it while the leave prompt is pending.
        topBar.selectYear(ctx.getSelectedTaxYear());
        navigator.show(navigator.currentId(), () -> {
            ctx.setSelectedTaxYear(year);
            topBar.selectYear(year);
        });
    }

    /** Re-reads NTN / ATL (taxpayer or open client) or the officer's details for the top bar. */
    public void refreshIdentity() {
        DashboardService service = new DashboardService(ctx);
        if (session.getRole() == UserRole.FBR_OFFICER) {
            Async.run(service::officerProfile, (Result<FbrOfficer> r) -> {
                if (r.isOk()) {
                    topBar.showOfficer(r.getValue().getOfficerCode(), r.getValue().getDesignation());
                }
            });
            return;
        }
        boolean taxpayerWork = session.getRole() == UserRole.TAXPAYER || session.isActingForClient();
        if (!taxpayerWork) {
            topBar.showTaxpayerBadges(null, null, false);
            workingAs.showClient(null, null);
            return;
        }
        String clientId = session.getActingClientId();
        Async.run(service::currentTaxpayer, (Result<Taxpayer> r) -> {
            if (ctx.getCurrentSession() != session || !Objects.equals(clientId, session.getActingClientId())) return;
            if (r.isOk()) {
                Taxpayer t = r.getValue();
                topBar.showTaxpayerBadges(t.getNtn(), t.getAtlStatus(), true);
                if (session.isActingForClient()) {
                    workingAs.showClient(t.getFullName(), t.getNtn());
                }
            }
        });
    }

    /** Called after a consultant opens a client: taxpayer menu appears, banner shows the client. */
    public void clientOpened() {
        if (ctx.getCurrentSession() != session || !session.isActingForClient()) return;
        workingAs.showClient(session.getActingClientName(), null);
        sidebar.rebuild(session);
        refreshIdentity();
        navigator.show(Navigator.DASHBOARD);
    }

    private void exitClient() {
        navigator.show(Navigator.CLIENTS, () -> {
            new ClientPortfolioController(ctx).exitClient();
            sidebar.rebuild(session);
            refreshIdentity();
        });
    }

    public void navigate(String screenId) {
        navigator.show(screenId);
    }

    public AppContext getCtx() {
        return ctx;
    }

    public Session getSession() {
        return session;
    }
}
