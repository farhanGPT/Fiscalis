package com.fiscalis.ui;

import com.fiscalis.app.AppContext;
import com.fiscalis.domain.UserRole;
import com.fiscalis.ui.shell.Navigator;
import javafx.application.Platform;

import java.time.LocalDate;

/** Phase 5b acceptance: UC4/UC5/UC6 on S5 Form 116 and UC7 on S6 Submit Return. */
public class Phase5bUi {

    public static void main(String[] args) {
        System.setProperty("fiscalis.pdfDir", "target");
        UiDriver.startFx();
        AppContext ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        UiDriver d = new UiDriver(ctx, "docs/screenshots");

        System.out.println("== UC5/UC6 Ali TY2027 balanced");
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.expectText("Carried forward from TY2026");
        d.expectText("6,500,000");
        d.expectText("Balanced");
        d.snap("p5b-01-ali-form116");

        System.out.println("== UC4 asset ledger");
        d.selectTab(1);
        d.expectText("8,000,000");
        d.expectText("House, Bahria Town");
        d.snap("p5b-02-ali-ledger");
        d.click("Add Asset");
        d.chooseInRow("Category", 3);
        d.typeInRow("Description", "Smoke cash");
        d.typeInRow("Historical purchase value", "0");
        d.pickDate(LocalDate.now());
        d.click("Add asset");
        d.expectText("Value must be greater than zero");
        d.typeInRow("Historical purchase value", "50,000");
        d.pickDate(LocalDate.now().plusDays(1));
        d.click("Add asset");
        d.sleep(500);
        d.expectText("cannot be in the future");
        d.pickDate(LocalDate.now());
        d.snap("p5b-03-add-asset");
        d.click("Add asset");
        d.sleep(1200);
        d.expectText("8,050,000");
        d.expectText("Gap detected");
        d.expectText("+PKR 50,000");
        d.snap("p5b-04-gap");

        d.click("Add Asset");
        d.chooseInRow("Category", 3);
        d.typeInRow("Description", "Smoke cash");
        d.typeInRow("Historical purchase value", "50,000");
        d.pickDate(LocalDate.now());
        d.click("Add asset");
        d.sleep(1000);
        d.expectText("Possible duplicate");
        d.click("Cancel");
        d.clickByTooltip("Delete");
        d.expectText("Delete asset?");
        d.click("Delete");
        d.sleep(1200);
        d.expectText("Balanced");
        d.expectNoText("Smoke cash");

        System.out.println("== UC6 Sara TY2026 gap and fix");
        ctx.setSelectedTaxYear(2026);
        d.login(UserRole.TAXPAYER, "61101-3333333-3");
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.expectText("Gap detected");
        d.expectText("+PKR 500,000");
        d.expectText("undeclared inflows");
        d.click("Show breakdown");
        d.snap("p5b-05-sara-gap");
        d.typeInRow("Annual personal expenses", "500,000");
        d.sleep(1500);
        d.expectText("Balanced");
        d.snap("p5b-06-sara-fixed");
        d.typeInRow("Annual personal expenses", "1,000,000");
        d.sleep(1500);
        d.expectText("Gap detected");
        d.click("Save Draft");
        d.sleep(1200);
        d.expectText("Saved as unbalanced");

        System.out.println("== UC7 Sara cannot submit");
        d.navigate(Navigator.SUBMIT);
        d.expectText("Wealth statement balanced  (gap +PKR 500,000)");
        d.tickCheckBox();
        d.click("Submit Return");
        d.click("Submit");
        d.sleep(1500);
        d.expectText("not balanced");
        d.snap("p5b-07-sara-not-balanced");

        System.out.println("== UC7 Ali submits TY2027");
        ctx.setSelectedTaxYear(2027);
        d.login(UserRole.TAXPAYER, "35202-1111111-1");
        d.navigate(Navigator.SUBMIT);
        d.snap("p5b-08-ali-submit");
        boolean before = d.isButtonEnabled("Submit Return");
        System.out.println(before ? "!! submit enabled before declaration" : "ok  submit disabled until declaration");
        if (before) {
            d.problems().add("declaration gate");
        }
        d.tickCheckBox();
        d.click("Submit Return");
        d.click("Submit");
        d.sleep(1800);
        d.expectText("Return submitted");
        d.expectText("ATL: Filer");
        d.expectText("Net payable PKR 66,000");
        d.click("Print acknowledgement");
        d.sleep(800);
        d.expectText("Saved Acknowledgement-TY2027.pdf");
        d.snap("p5b-09-ack");

        d.navigate(Navigator.SUBMIT);
        d.expectText("This return is Submitted and locked for editing");
        d.navigate(Navigator.FORM_116);
        d.sleep(800);
        d.expectText("locked for editing");
        d.selectTab(1);
        boolean addEnabled = d.isButtonEnabled("Add Asset");
        System.out.println(addEnabled ? "!! Add Asset enabled on submitted return" : "ok  ledger read-only after submit");
        if (addEnabled) {
            d.problems().add("ledger editable after submit");
        }

        System.out.println("PROBLEMS: " + d.problems());
        Platform.exit();
        System.exit(d.problems().isEmpty() ? 0 : 1);
    }
}
