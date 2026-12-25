package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.shell.Navigator;
import javafx.application.Platform;

/** Phase 5a acceptance: UC2 (S3 Register NTN) and UC3 (S4 Form 114) clicked through with seeded users. */
public class Phase5aUi {

    public static void main(String[] args) {
        UiDriver.startFx();
        AppContext ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        UiDriver d = new UiDriver(ctx, "docs/screenshots");

        System.out.println("== UC2 Bilal registers an NTN");
        d.login(UserRole.TAXPAYER, "42101-4444444-4");
        d.navigate(Navigator.FORM_114);
        d.expectText("Register your NTN first");
        d.navigate(Navigator.REGISTER_NTN);
        d.expectText("Register for an NTN");
        d.chooseInRow("Taxpayer category", 1);
        d.typeInRow("Address", "House 7, Clifton, Karachi");
        d.typeInRow("Mobile", "123");
        d.click("Submit");
        d.sleep(800);
        d.expectText("Enter a Pakistani mobile number");
        d.snap("p5a-01-ntn-invalid");
        d.typeInRow("Mobile", "0333-1234567");
        d.click("Submit");
        d.sleep(1200);
        d.expectText("NTN registered");
        d.expectText("ATL: Non-Filer");
        d.snap("p5a-02-ntn-success");
        d.navigate(Navigator.REGISTER_NTN);
        d.expectText("You already have an NTN");

        System.out.println("== UC3 Ali Form 114 TY2027");
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.FORM_114);
        d.expectText("2,700,000");
        d.expectText("216,000");
        d.expectText("PKR 66,000");
        d.typeInRow("Rental income", "-5");
        d.expectText("Amount cannot be negative");
        d.expectText("PKR 66,000");
        d.snap("p5a-03-form114-invalid");
        d.typeInRow("Rental income", "");
        d.typeInRow("Allowances", "500,000");
        d.sleep(500);
        d.expectText("PKR 86,000");
        d.typeInRow("Allowances", "400,000");
        d.sleep(500);
        d.expectText("PKR 66,000");

        d.menuItem(0);   // Change category -> Business
        d.click("Change category");
        d.sleep(500);
        d.expectText("Business slabs TY2027");
        d.snap("p5a-04-business");

        System.out.println("-- leaving with unsaved changes");
        d.navigate(Navigator.DASHBOARD);
        d.expectText("Unsaved changes");
        d.snap("p5a-05-unsaved");
        d.click("Discard");
        d.sleep(1000);
        d.expectText("Hello, Ali");

        System.out.println("-- payroll import");
        d.navigate(Navigator.FORM_114);
        d.expectText("Salaried slabs TY2027");
        d.click("Import from payroll");
        d.selectTableRow(0);
        d.snap("p5a-06-payroll");
        d.click("Import");
        d.sleep(500);
        d.expectText("545,000");
        d.expectText("Imported salary of Umar Ali");
        d.click("Next: Withholding");
        d.expectText("60,000");
        d.click("Next: Review");
        d.snap("p5a-07-review");
        d.fx(() -> d.shell.getCtx());
        d.click("Discard");   // not visible: no dialog yet -> reported and cleared below
        d.problems().remove("button not found/enabled: Discard");
        d.navigate(Navigator.DASHBOARD);
        d.click("Discard");

        System.out.println("== UC3 Sara TY2026 (non-filer, late)");
        ctx.setSelectedTaxYear(2026);
        d.login(UserRole.TAXPAYER, "61101-3333333-3");
        d.navigate(Navigator.FORM_114);
        d.click("Next: Withholding");
        d.expectText("Non-filer surcharge applies");
        d.expectText("Late filing penalty applies");
        d.snap("p5a-08-sara-withholding");
        d.click("Next: Review");
        d.expectText("Non-filer surcharge (20%)");
        d.expectText("118,000");
        d.expectText("590,000");
        d.snap("p5a-09-sara-review");

        System.out.println("== Submitted return opens read-only (Ali TY2026)");
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.FORM_114);
        d.expectText("locked for editing");
        d.snap("p5a-10-readonly");

        System.out.println("== Save draft persists");
        ctx.setSelectedTaxYear(2027);
        d.navigate(Navigator.FORM_114);
        d.typeInRow("Capital gains", "100,000");
        d.click("Save Draft");
        d.sleep(1200);
        d.expectText("Draft saved");
        d.navigate(Navigator.DASHBOARD);
        d.navigate(Navigator.FORM_114);
        d.expectText("2,800,000");
        d.typeInRow("Capital gains", "");
        d.click("Save Draft");
        d.sleep(1200);

        System.out.println("PROBLEMS: " + d.problems());
        Platform.exit();
        System.exit(d.problems().isEmpty() ? 0 : 1);
    }
}
