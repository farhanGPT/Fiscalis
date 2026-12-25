package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.shell.Navigator;
import javafx.application.Platform;

/** Phase 5d acceptance: UC10 (S9 clients), UC11 (S10 audit center), UC12 (S11 notice dialog), S12. */
public class Phase5dUi {

    public static void main(String[] args) {
        System.setProperty("fiscalis.pdfDir", "target");
        UiDriver.startFx();
        AppContext ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        UiDriver d = new UiDriver(ctx, "docs/screenshots");

        System.out.println("== UC10 Hassan's portfolio");
        d.login(UserRole.CONSULTANT, "35201-5555555-5");
        d.sleep(600);
        d.expectText("Ali Raza");
        d.expectText("Noor Fatima");
        d.expectText("Sara Khan");
        d.expectNoText("Bilal Ahmed");
        d.snap("p5d-01-clients");
        d.click("Add Client");
        d.typeByPrompt("35202-1234567-1 or 1234567-8", "12345-1234567-1");
        d.click("Find");
        d.sleep(800);
        d.expectText("No taxpayer found");
        d.typeByPrompt("35202-1234567-1 or 1234567-8", "42101-4444444-4");
        d.click("Find");
        d.sleep(800);
        d.expectText("Bilal Ahmed");
        d.expectText("42101-*****44-4");
        d.snap("p5d-02-confirm-client");
        d.tickCheckBox();
        d.click("Confirm");
        d.sleep(1200);
        d.expectText("Bilal Ahmed added");
        d.click("Add Client");
        d.typeByPrompt("35202-1234567-1 or 1234567-8", "42101-4444444-4");
        d.click("Find");
        d.sleep(800);
        d.expectText("already your client");
        d.click("Cancel");
        d.typeByPrompt("Search by name, NTN or CNIC", "bilal");
        d.sleep(400);
        d.expectNoText("Sara Khan");
        d.clickNth("Remove", 0);
        d.sleep(800);
        d.expectText("Remove client?");
        d.clickNth("Remove", 1);
        d.sleep(1200);
        d.expectText("Bilal Ahmed removed");

        System.out.println("-- open Ali");
        d.typeByPrompt("Search by name, NTN or CNIC", "ali");
        d.clickNth("Open", 0);
        d.sleep(1500);
        d.expectText("Working as: Ali Raza");
        d.expectText("Hello, Ali");
        d.expectText("CLIENT WORK");
        d.snap("p5d-03-working-as");
        d.navigate(Navigator.FORM_114);
        d.expectText("2,700,000");
        d.click("Exit client");
        d.sleep(1200);
        d.expectNoText("Working as:");
        d.expectText("Firm dashboard");

        System.out.println("== UC11 Imran flags Ali TY2026");
        d.login(UserRole.FBR_OFFICER, "61101-6666666-6");
        d.typeByPrompt("Search by NTN or CNIC", "42101-4444444-4");
        d.click("Search");
        d.sleep(1000);
        d.expectText("Nothing to audit");
        d.typeByPrompt("Search by NTN or CNIC", "1234561-3");
        d.click("Search");
        d.sleep(1500);
        d.expectText("Ali Raza");
        d.expectText("Read-only for officers");
        d.snap("p5d-04-audit-review");
        d.click("Flag for Audit");
        d.sleep(800);
        d.expectText("Enter the reason for the audit");
        d.typeByPrompt("Why is this return being selected for audit?", "Unexplained increase in bank balance");
        d.typeByPrompt("e.g. Wealth statement - bank balance", "Wealth statement - bank balance");
        d.click("Flag for Audit");
        d.sleep(1800);
        d.expectText("Under Audit");
        d.expectText("Unexplained increase in bank balance");
        d.snap("p5d-05-flagged");

        System.out.println("== UC12 Imran issues a Section 177 notice");
        d.click("Issue Notice");
        d.sleep(600);
        d.fx(() -> {
            javafx.scene.Node card = d.scene.getRoot().lookupAll(".role-card").iterator().next();
            card.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED,
                    0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 1, false, false, false, false,
                    true, false, false, true, false, false, null));
        });
        d.sleep(1000);
        d.expectText("Section 177 — Audit");
        d.click("Preview");
        d.sleep(800);
        d.expectText("Enter the line item");
        d.typeByPrompt("e.g. Wealth statement - bank balance", "Wealth statement - bank balance");
        d.typeByPrompt("Grounds for the notice", "Unexplained increase");
        d.click("Preview");
        d.sleep(1000);
        d.expectText("Notice under Section 177 - Audit");
        d.snap("p5d-06-preview");
        d.click("Issue Notice");
        d.sleep(500);
        d.expectText("Issue this notice?");
        d.click("Issue");
        d.sleep(1800);
        d.expectText("Notice issued");
        d.click("Export PDF");
        d.sleep(800);
        d.expectText("Saved NTC-177-2026-");
        d.snap("p5d-07-issued");
        d.click("Done");
        d.sleep(1200);
        d.expectText("Notice Issued");

        d.navigate(Navigator.NOTICES_ISSUED);
        d.sleep(800);
        d.expectText("NTC-177-2026-");
        d.snap("p5d-08-notices-issued");

        System.out.println("-- Section 122 on a non-flagged return -> blocked");
        d.navigate(Navigator.AUDIT_CENTER);
        d.typeByPrompt("Search by NTN or CNIC", "2345672-5");
        d.click("Search");
        d.sleep(1500);
        d.expectText("Noor Fatima");
        boolean issueEnabled = d.isButtonEnabled("Issue Notice");
        System.out.println(issueEnabled ? "!! Issue Notice enabled on a Submitted return" : "ok  Issue Notice disabled until flagged");
        if (issueEnabled) {
            d.problems().add("issue enabled");
        }

        System.out.println("== Hassan with Ali open sees the notice");
        d.login(UserRole.CONSULTANT, "35201-5555555-5");
        d.sleep(600);
        d.typeByPrompt("Search by name, NTN or CNIC", "ali");
        d.clickNth("Open", 0);
        d.sleep(1500);
        d.navigate(Navigator.NOTICES);
        d.sleep(800);
        d.expectText("Notice under Section 177 - Audit");

        System.out.println("PROBLEMS: " + d.problems());
        Platform.exit();
        System.exit(d.problems().isEmpty() ? 0 : 1);
    }
}
