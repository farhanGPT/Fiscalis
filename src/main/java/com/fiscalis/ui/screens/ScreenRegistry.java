package com.fiscalis.ui.screens;

import com.fiscalis.app.AppContext;
import com.fiscalis.ui.shell.AppShell;
import com.fiscalis.ui.shell.Navigator;

/** Tells the navigator how to build each screen (a new instance per visit). */
public final class ScreenRegistry {

    private ScreenRegistry() { }

    public static void registerAll(Navigator nav, AppContext ctx, AppShell shell) {
        nav.register(Navigator.DASHBOARD, () -> new TaxpayerDashboard(ctx, shell));
        nav.register(Navigator.FORM_114, () -> new Form114Screen(ctx, shell));
        nav.register(Navigator.FORM_116, () -> new Form116Screen(ctx, shell));
        nav.register(Navigator.SUBMIT, () -> new SubmitReturnScreen(ctx, shell));
        nav.register(Navigator.PSID, () -> new PsidPaymentsScreen(ctx, shell));
        nav.register(Navigator.NOTICES, () -> new AuditNoticesScreen(ctx, shell));
        nav.register(Navigator.REGISTER_NTN, () -> new RegisterNtnScreen(ctx, shell));
        nav.register(Navigator.CLIENTS, () -> new ClientsScreen(ctx, shell));
        nav.register(Navigator.AUDIT_CENTER, () -> new AuditCenterScreen(ctx, shell));
        nav.register(Navigator.NOTICES_ISSUED, () -> new NoticesIssuedScreen(ctx, shell));
    }
}
