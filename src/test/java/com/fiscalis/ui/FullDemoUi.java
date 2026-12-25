package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.screens.LoginScreen;
import com.fiscalis.ui.shell.Navigator;
import javafx.application.Platform;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import java.time.LocalDate;
import java.util.Iterator;

/** Phase 6 gate: runs docs/DEMO_SCRIPT.md top to bottom against a fresh database. */
public class FullDemoUi {

    private static UiDriver d;

    public static void main(String[] args) {
        System.setProperty("fiscalis.pdfDir", "target");
        UiDriver.startFx();
        AppContext ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        d = new UiDriver(ctx, "docs/screenshots");

        step("1 Hassan: login screen, role mismatch, portfolio");
        d.fx(() -> d.content.getChildren().setAll(new LoginScreen(ctx, s -> { })));
        clickNode(".role-card", 0);                     // Taxpayer card
        d.click("Continue");
        d.typeByPrompt("35202-1234567-1", "3520155555555");
        d.expectText("35201-5555555-5");                // dashes inserted while typing
        d.typePassword("Fiscalis@123");
        d.click("Sign in");
        d.sleep(1500);
        d.expectText("This account is not registered as Taxpayer");
        d.login(UserRole.CONSULTANT, "35201-5555555-5");
        d.expectText("Noor Fatima");
        d.click("Add Client");
        d.typeByPrompt("35202-1234567-1 or 1234567-8", "42101-4444444-4");
        d.click("Find");
        d.sleep(800);
        d.expectText("42101-*****44-4");
        d.tickCheckBox();
        d.click("Confirm");
        d.sleep(1200);
        d.click("Add Client");
        d.typeByPrompt("35202-1234567-1 or 1234567-8", "42101-4444444-4");
        d.click("Find");
        d.sleep(800);
        d.expectText("already your client");
        d.click("Cancel");
        d.typeByPrompt("Search by name, NTN or CNIC", "bilal");
        d.clickNth("Remove", 0);
        d.clickNth("Remove", 1);
        d.sleep(1200);
        d.expectText("Bilal Ahmed removed");
        d.expectText("Noor Fatima");                     // filter reset after the reload
        d.typeByPrompt("Search by name, NTN or CNIC", "ali");
        d.clickNth("Open", 0);
        d.sleep(1500);
        d.expectText("Working as: Ali Raza");
        d.click("Exit client");
        d.sleep(800);

        step("2 Ali: Form 114, payroll, ledger, wealth");
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.expectText("PKR 66,000");
        d.expectText("30/09/2027");
        d.navigate(Navigator.FORM_114);
        d.expectText("Salaried slabs TY2027");
        d.typeInRow("Rental income", "-5");
        d.expectText("Amount cannot be negative");
        d.typeInRow("Rental income", "");
        d.typeInRow("Allowances", "500,000");
        d.sleep(400);
        d.expectText("PKR 86,000");
        d.typeInRow("Allowances", "400,000");
        d.click("Import from payroll");
        d.selectTableRow(0);
        d.click("Import");
        d.expectText("545,000");
        d.navigate(Navigator.DASHBOARD);
        d.expectText("Unsaved changes");
        d.click("Discard");
        d.sleep(800);
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.expectText("Carried forward from TY2026");
        d.expectText("Balanced");
        d.selectTab(1);
        d.expectText("PKR 8,000,000");
        d.click("Add Asset");
        d.chooseInRow("Category", 3);
        d.typeInRow("Description", "Cash in wallet");
        d.typeInRow("Historical purchase value", "0");
        d.pickDate(LocalDate.now());
        d.click("Add asset");
        d.expectText("Value must be greater than zero");
        d.typeInRow("Historical purchase value", "50,000");
        d.click("Add asset");
        d.sleep(1200);
        d.expectText("+PKR 50,000");
        d.clickByTooltip("Delete");
        d.click("Delete");
        d.sleep(1200);
        d.expectText("Balanced");

        step("3 Ali submits");
        d.navigate(Navigator.SUBMIT);
        d.tickCheckBox();
        d.click("Submit Return");
        d.click("Submit");
        d.sleep(1800);
        d.expectText("Return submitted");
        d.expectText("ATL: Filer");
        d.click("Print acknowledgement");
        d.navigate(Navigator.FORM_114);
        d.expectText("This return is Submitted and locked for editing");

        step("4 Ali PSID and payment");
        d.navigate(Navigator.PSID);
        d.sleep(800);
        d.click("Generate PSID");
        d.sleep(1200);
        d.expectText("PKR 66,000");
        d.clickNth("Save as PDF", 0);
        d.click("Generate PSID");
        d.sleep(800);
        d.click("Reuse existing");
        d.clickNth("Pay Now", 0);
        d.sleep(600);
        clickNode(".method-card", 0);
        d.click("Confirm payment");
        d.sleep(2500);
        d.expectText("Payment successful");
        d.click("Download PDF");
        d.click("Done");
        d.sleep(800);
        d.click("View CPR");
        d.sleep(800);
        d.expectText("This slip is already paid");
        d.click("Done");

        step("5 Imran flags and issues a notice");
        d.login(UserRole.FBR_OFFICER, "61101-6666666-6");
        d.typeByPrompt("Search by NTN or CNIC", "42101-4444444-4");
        d.click("Search");
        d.sleep(1000);
        d.expectText("Nothing to audit");
        d.typeByPrompt("Search by NTN or CNIC", "1234561-3");
        d.click("Search");
        d.sleep(1500);
        d.selectTableRow(1);                             // TY2026 (TY2027 is listed first)
        d.sleep(1200);
        d.expectText("TY2026 return of Ali Raza");
        d.click("Flag for Audit");
        d.expectText("Enter the reason for the audit");
        d.typeByPrompt("Why is this return being selected for audit?", "Unexplained increase in bank balance");
        d.typeByPrompt("e.g. Wealth statement - bank balance", "Wealth statement - bank balance");
        d.click("Flag for Audit");
        d.sleep(2000);
        d.selectTableRow(1);
        d.sleep(1200);
        d.click("Issue Notice");
        clickNode(".role-card", 0);
        d.sleep(1000);
        d.typeByPrompt("e.g. Wealth statement - bank balance", "Wealth statement - bank balance");
        d.typeByPrompt("Grounds for the notice", "Unexplained increase");
        d.click("Preview");
        d.sleep(1000);
        d.click("Issue Notice");
        d.click("Issue");
        d.sleep(1800);
        d.expectText("Notice issued");
        d.click("Export PDF");
        d.click("Done");
        d.sleep(1500);
        d.selectTableRow(0);                             // TY2027: submitted, not flagged
        d.sleep(1200);
        boolean issue = d.isButtonEnabled("Issue Notice");
        System.out.println(issue ? "!! Issue Notice enabled for TY2027" : "ok  Issue Notice disabled for TY2027");
        if (issue) {
            d.problems().add("issue enabled for TY2027");
        }
        d.navigate(Navigator.NOTICES_ISSUED);
        d.sleep(800);
        d.expectText("NTC-177-2026-");

        step("6 Ali and Hassan see the notice");
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.NOTICES);
        d.sleep(800);
        d.expectText("Notice under Section 177 - Audit");
        d.click("Download PDF");
        d.login(UserRole.CONSULTANT, "35201-5555555-5");
        d.typeByPrompt("Search by name, NTN or CNIC", "ali");
        d.clickNth("Open", 0);
        d.sleep(1500);
        d.navigate(Navigator.NOTICES);
        d.sleep(800);
        d.expectText("Notice under Section 177 - Audit");

        d.click("Sign out");
        if (d.fxGet(ctx::getCurrentSession) != null) {
            throw new AssertionError("Consultant session still active after sign-out");
        }

        step("7 Sara: surcharge, penalty, reconciler, ATM decline");
        ctx.setSelectedTaxYear(2026);
        d.login(UserRole.TAXPAYER, "61101-3333333-3");
        d.expectText("ATL: Non-Filer");
        d.navigate(Navigator.FORM_114);
        d.click("Next: Withholding");
        d.expectText("Late filing penalty applies");
        d.click("Next: Review");
        d.expectText("Non-filer surcharge (20%)");
        d.expectText("PKR 118,000");
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.expectText("+PKR 500,000");
        d.click("Show breakdown");
        d.navigate(Navigator.SUBMIT);
        d.tickCheckBox();
        d.click("Submit Return");
        d.click("Submit");
        d.sleep(1500);
        d.expectText("not balanced");
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.typeInRow("Annual personal expenses", "500,000");
        d.sleep(1500);
        d.expectText("Balanced");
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
        d.sleep(600);
        clickNode(".method-card", 1);
        d.click("Confirm payment");
        d.sleep(2500);
        d.expectText("ATM daily limit exceeded");
        clickNode(".method-card", 0);
        d.click("Confirm payment");
        d.sleep(2500);
        d.expectText("Payment successful");
        d.click("Done");
        ctx.setSelectedTaxYear(2027);

        step("8 Bilal registers an NTN");
        d.login(UserRole.TAXPAYER, "42101-4444444-4");
        d.expectText("No NTN");
        d.click("Register NTN");
        d.sleep(800);
        d.chooseInRow("Taxpayer category", 1);
        d.typeInRow("Address", "House 7, Clifton, Karachi");
        d.typeInRow("Mobile", "123");
        d.click("Submit");
        d.sleep(800);
        d.expectText("Enter a Pakistani mobile number");
        d.typeInRow("Mobile", "0333-1234567");
        d.click("Submit");
        d.sleep(1200);
        d.expectText("NTN registered");
        d.navigate(Navigator.REGISTER_NTN);
        d.expectText("You already have an NTN");

        step("9 lockout");
        d.fx(() -> d.content.getChildren().setAll(new LoginScreen(ctx, s -> { })));
        clickNode(".role-card", 0);
        d.click("Continue");
        d.typeByPrompt("35202-1234567-1", "4210144444444");
        for (int i = 0; i < 6; i++) {
            d.typePassword("wrong");
            d.click("Sign in");
            d.sleep(900);
        }
        d.expectText("Account locked for 15 minutes");
        d.typePassword("Fiscalis@123");
        d.click("Sign in");
        d.sleep(900);
        d.expectText("Account locked for 15 minutes");
        d.snap("p6-demo-end");

        System.out.println("PROBLEMS: " + d.problems());
        Platform.exit();
        System.exit(d.problems().isEmpty() ? 0 : 1);
    }

    private static void step(String name) {
        System.out.println("== " + name);
    }

    /** Clicks the n-th node with a style class (role cards, payment method cards). */
    private static void clickNode(String selector, int index) {
        d.fx(() -> {
            Iterator<javafx.scene.Node> it = d.scene.getRoot().lookupAll(selector).iterator();
            javafx.scene.Node target = null;
            for (int i = 0; i <= index && it.hasNext(); i++) {
                target = it.next();
            }
            if (target == null) {
                d.problems().add("node not found " + selector);
                return;
            }
            target.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                    false, false, false, false, true, false, false, true, false, false, null));
        });
        d.sleep(600);
    }
}
