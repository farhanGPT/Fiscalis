package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.FlagAuditController;
import com.fiscalis.controller.AuditNoticeController;
import com.fiscalis.controller.LoginController;
import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.shell.Navigator;
import javafx.application.Platform;

import java.time.LocalDate;

/** Phase 5c acceptance: UC8 + UC9 on S7, and the taxpayer's S8 Audit Notices. */
public class Phase5cUi {

    public static void main(String[] args) {
        System.setProperty("fiscalis.pdfDir", "target");
        UiDriver.startFx();
        AppContext ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        UiDriver d = new UiDriver(ctx, "docs/screenshots");

        System.out.println("== UC8 Ali TY2027 draft -> NOT_SUBMITTED");
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.PSID);
        d.sleep(800);
        d.click("Generate PSID");
        d.sleep(800);
        d.expectText("Submit the return first");
        d.snap("p5c-01-not-submitted");
        d.navigate(Navigator.NOTICES);
        d.expectText("No audit notices");

        System.out.println("== UC8 + UC9 Noor TY2026");
        ctx.setSelectedTaxYear(2026);
        d.login(UserRole.TAXPAYER, "37405-2222222-2");
        d.navigate(Navigator.PSID);
        d.sleep(800);
        d.expectText("10,000");
        d.click("Generate PSID");
        d.sleep(1200);
        d.expectText("PSID generated");
        d.expectText("PAYMENT SLIP ID (PSID)");
        d.expectText("Unpaid");
        d.snap("p5c-02-slip");
        d.clickNth("Save as PDF", 0);
        d.sleep(800);
        d.expectText("Saved PSID-");
        d.click("Generate PSID");
        d.sleep(1000);
        d.expectText("An unpaid slip already exists");
        d.click("Reuse existing");
        d.sleep(800);

        d.clickNth("Pay Now", 0);
        d.sleep(800);
        d.expectText("Choose how to pay");
        d.fx(() -> {
            javafx.scene.Node card = d.scene.getRoot().lookupAll(".method-card").iterator().next();
            card.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED,
                    0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 1, false, false, false, false,
                    true, false, false, true, false, false, null));
        });
        d.snap("p5c-03-pay-dialog");
        d.click("Confirm payment");
        d.sleep(2500);
        d.expectText("Payment successful");
        d.expectText("CPR");
        d.snap("p5c-04-cpr");
        d.click("Download PDF");
        d.sleep(800);
        d.expectText("Saved CPR");
        d.click("Done");
        d.sleep(800);
        d.expectText("Paid");
        d.click("View CPR");
        d.sleep(1000);
        d.expectText("This slip is already paid");
        d.click("Done");

        System.out.println("== UC9 ATM over 500,000 declines (Sara after balancing and submitting)");
        d.login(UserRole.TAXPAYER, "61101-3333333-3");
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.typeInRow("Annual personal expenses", "500,000");
        d.sleep(1500);
        d.navigate(Navigator.SUBMIT);
        d.tickCheckBox();
        d.click("Submit Return");
        d.click("Submit");
        d.sleep(1800);
        d.expectText("Return submitted");
        d.navigate(Navigator.PSID);
        d.sleep(800);
        d.click("Generate PSID");
        d.sleep(1200);
        d.expectText("733,000");
        d.clickNth("Pay Now", 0);
        d.sleep(800);
        d.fx(() -> {
            java.util.Iterator<javafx.scene.Node> it = d.scene.getRoot().lookupAll(".method-card").iterator();
            it.next();
            javafx.scene.Node atm = it.next();
            atm.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED,
                    0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 1, false, false, false, false,
                    true, false, false, true, false, false, null));
        });
        d.click("Confirm payment");
        d.sleep(2500);
        d.expectText("ATM daily limit exceeded");
        d.snap("p5c-05-declined");
        d.fx(() -> {
            javafx.scene.Node online = d.scene.getRoot().lookupAll(".method-card").iterator().next();
            online.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED,
                    0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 1, false, false, false, false,
                    true, false, false, true, false, false, null));
        });
        d.click("Confirm payment");
        d.sleep(2500);
        d.expectText("Payment successful");
        d.click("Done");

        System.out.println("== S8 Ali sees an issued notice");
        d.fx(() -> {
            LoginController lc = new LoginController(ctx);
            lc.selectRole(UserRole.FBR_OFFICER);
            lc.login("61101-6666666-6", "Fiscalis@123");
            FlagAuditController f = new FlagAuditController(ctx);
            String rid = f.searchTaxpayer("1234561-3").getValue().returns().get(0).returnId();
            f.flagForAudit(rid, "Unexplained increase", "Wealth statement - bank balance");
            AuditNoticeController n = new AuditNoticeController(ctx);
            n.issueNotice(rid, NoticeSection.SECTION_177);
            n.submitNoticeDetails("Wealth statement - bank balance", "Unexplained increase", LocalDate.now().plusDays(14));
            n.confirmIssue(true);
        });
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.NOTICES);
        d.sleep(800);
        d.expectText("Notice under Section 177 - Audit");
        d.expectText("Wealth statement - bank balance");
        d.snap("p5c-06-notice");
        d.click("Download PDF");
        d.sleep(800);
        d.expectText("Saved NTC-177-2026-");

        System.out.println("PROBLEMS: " + d.problems());
        Platform.exit();
        System.exit(d.problems().isEmpty() ? 0 : 1);
    }
}
