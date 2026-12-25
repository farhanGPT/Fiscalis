package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.ClientRow;
import com.fiscalis.controller.view.Form114View;
import com.fiscalis.controller.view.LedgerView;
import com.fiscalis.controller.view.SubmissionAck;
import com.fiscalis.controller.view.TaxpayerReturns;
import com.fiscalis.controller.view.WealthView;
import com.fiscalis.document.AuditNotice;
import com.fiscalis.document.CprReceipt;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.domain.Asset;
import com.fiscalis.domain.AssetCategory;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.IncomeCodes;
import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.TaxLine;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.domain.UserRole;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;
import java.util.List;

/**
 * Phase 3 gate: drives the 12 controllers from the console (no JavaFX) and prints PASS/FAIL.
 * Always resets the demo data first, so it can be run again and again.
 * mvn -q compile exec:java -Dexec.mainClass=com.fiscalis.controller.ControllerSmokeMain
 */
public class ControllerSmokeMain {

    private static final String PW = "Fiscalis@123";
    private static int passed;
    private static int failed;
    private static AppContext ctx;

    public static void main(String[] args) {
        ctx = new AppContext();
        ctx.resetDatabase();
        ctx.initializeDatabase();
        System.out.println("Demo data reset. Tax year " + ctx.getSelectedTaxYear());

        uc1Login();
        uc2RegisterNtn();
        uc3Form114();
        uc4to6Wealth();
        uc7Submit();
        uc8and9PsidAndPay();
        uc10Clients();
        uc11and12Audit();

        System.out.println();
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------- helpers

    private static void check(String name, boolean ok, Object detail) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name + "  -> " + detail);
        }
    }

    private static boolean code(Result<?> r, String expected) {
        return !r.isOk() && expected.equals(r.getCode());
    }

    private static boolean money(BigDecimal actual, long expected) {
        return actual != null && actual.compareTo(BigDecimal.valueOf(expected)) == 0;
    }

    private static Session login(UserRole role, String cnic) {
        LoginController c = new LoginController(ctx);
        c.selectRole(role);
        Result<Session> r = c.login(cnic, PW);
        if (!r.isOk()) {
            throw new IllegalStateException("Login failed for " + cnic + ": " + r);
        }
        return r.getValue();
    }

    private static String returnIdOf(String cnic, int year) {
        Taxpayer t = ctx.getUserDAO().findTaxpayerByCnicOrNtn(cnic);
        return ctx.getTaxReturnDAO().findDraft(t.getUserId(), year).getReturnId();
    }

    // ---------------------------------------------------------------- 1. UC1

    private static void uc1Login() {
        System.out.println("\n== 1. UC1 Login");
        LoginController c = new LoginController(ctx);
        c.selectRole(UserRole.TAXPAYER);
        Result<Session> ok = c.login("35202-1111111-1", PW);
        check("UC1 Ali logs in as taxpayer", ok.isOk(), ok);
        check("UC1 dashboard name", ok.isOk() && "Ali Raza".equals(ok.getValue().getDisplayName()), ok);

        LoginController noDash = new LoginController(ctx);
        noDash.selectRole(UserRole.TAXPAYER);
        check("UC1 CNIC without dashes accepted", noDash.login("3520211111111", PW).isOk(), "");

        LoginController wrongRole = new LoginController(ctx);
        wrongRole.selectRole(UserRole.CONSULTANT);
        check("UC1 Ali as consultant -> ROLE_MISMATCH", code(wrongRole.login("35202-1111111-1", PW), "ROLE_MISMATCH"), "");

        LoginController badCnic = new LoginController(ctx);
        badCnic.selectRole(UserRole.TAXPAYER);
        check("UC1 short CNIC -> INVALID_CNIC", code(badCnic.login("35202-111", PW), "INVALID_CNIC"), "");

        // throwaway user so the demo accounts never get locked
        Taxpayer temp = new Taxpayer("smoke-lock-user", "9999999999999", "Lock Test", "lock@example.com",
                ctx.getPasswordHasher().hash(PW), 0, null, null, null, AtlStatus.NON_FILER, null, null);
        ctx.getUserDAO().save(temp);
        LoginController lock = new LoginController(ctx);
        lock.selectRole(UserRole.TAXPAYER);
        Result<Session> last = null;
        for (int i = 0; i < 5; i++) {
            last = lock.login("99999-9999999-9", "wrong-password");
        }
        check("UC1 5th wrong password locks", code(last, "ACCOUNT_LOCKED") || code(last, "INVALID_LOGIN"), last);
        check("UC1 correct password after 5 failures -> ACCOUNT_LOCKED",
                code(lock.login("99999-9999999-9", PW), "ACCOUNT_LOCKED"), "");
        ctx.logout();
    }

    // ---------------------------------------------------------------- 2. UC2

    private static void uc2RegisterNtn() {
        System.out.println("\n== 2. UC2 Register NTN");
        login(UserRole.TAXPAYER, "42101-4444444-4");
        NtnRegistrationController c = new NtnRegistrationController(ctx);
        Result<Taxpayer> sel = c.selectRegisterNtn();
        check("UC2 Bilal has no NTN", sel.isOk() && !sel.getValue().hasNtn(), sel);
        check("UC2 mobile 123 -> INVALID_FIELDS",
                code(c.submitRegistration(TaxpayerCategory.BUSINESS, "House 7, Clifton, Karachi", "123"), "INVALID_FIELDS"), "");
        Result<String> ntn = c.submitRegistration(TaxpayerCategory.BUSINESS, "House 7, Clifton, Karachi", "0333-1234567");
        check("UC2 NTN issued NNNNNNN-C", ntn.isOk() && ntn.getValue().matches("\\d{7}-\\d"), ntn);
        Taxpayer bilal = ctx.getUserDAO().findTaxpayerByCnicOrNtn("42101-4444444-4");
        check("UC2 Bilal now Non-Filer with NTN", bilal.hasNtn() && bilal.getAtlStatus() == AtlStatus.NON_FILER, bilal.getNtn());
        Result<String> again = new NtnRegistrationController(ctx)
                .submitRegistration(TaxpayerCategory.BUSINESS, "House 7, Clifton, Karachi", "03331234567");
        check("UC2 second registration -> NTN_EXISTS", code(again, "NTN_EXISTS") && ntn.getValue().equals(again.getValue()), again);
        ctx.logout();
    }

    // ---------------------------------------------------------------- 3. UC3

    private static void uc3Form114() {
        System.out.println("\n== 3. UC3 Form 114");
        login(UserRole.TAXPAYER, "35202-1111111-1");
        FileReturnController c = new FileReturnController(ctx);
        Result<Form114View> open = c.openForm114(2027);
        check("UC3 Ali TY2027 opens existing draft", open.isOk() && !open.getValue().isNew() && open.getValue().editable(), open);
        ReturnSummary s = open.getValue().summary();
        check("UC3 Ali gross 2,700,000", money(s.grossIncome(), 2_700_000), s.grossIncome());
        check("UC3 Ali tax 216,000", money(s.calculatedTaxLiability(), 216_000), s.calculatedTaxLiability());
        check("UC3 Ali withholding 150,000", money(s.withholdingTaxPaid(), 150_000), s.withholdingTaxPaid());
        check("UC3 Ali net 66,000", money(s.netPayable(), 66_000), s.netPayable());

        Result<ReturnSummary> bad = c.enterIncome(IncomeCodes.RENTAL_INCOME, new BigDecimal("-5"));
        check("UC3 negative amount -> INVALID_AMOUNT", code(bad, "INVALID_AMOUNT"), bad);
        check("UC3 totals unchanged after invalid amount", money(c.getTaxReturn().getGrossIncome(), 2_700_000), "");

        Result<ReturnSummary> biz = c.changeCategory(TaxpayerCategory.BUSINESS);
        check("UC3 change category -> business strategy", biz.isOk() && biz.getValue().strategyName().startsWith("Business"),
                biz.isOk() ? biz.getValue().strategyName() : biz);
        c.discardDraft();   // not saved: Ali's draft stays salaried

        ctx.logout();
        login(UserRole.TAXPAYER, "61101-3333333-3");
        Result<Form114View> sara = new FileReturnController(ctx).openForm114(2026);
        List<TaxLine> lines = sara.getValue().summary().lines();
        check("UC3 Sara base tax 590,000", money(lines.get(0).amount(), 590_000), lines);
        check("UC3 Sara non-filer surcharge 118,000", lines.size() > 1 && money(lines.get(1).amount(), 118_000), lines);
        check("UC3 Sara late penalty line exists", lines.size() > 2 && lines.get(2).label().startsWith("Late filing penalty"), lines);
        check("UC3 Sara late penalty 55,000 when 55 days late",
                sara.getValue().summary().daysLate() != 55 || money(lines.get(2).amount(), 55_000), lines);
        ctx.logout();
    }

    // ---------------------------------------------------------------- 4. UC4-UC6

    private static void uc4to6Wealth() {
        System.out.println("\n== 4. UC4/UC5/UC6 Wealth");
        login(UserRole.TAXPAYER, "35202-1111111-1");
        Result<WealthView> wv = new WealthStatementController(ctx).openWealthStatement(2027);
        check("UC5 Ali TY2027 opening carried forward 6,500,000 / 800,000",
                wv.isOk() && money(wv.getValue().statement().getTotalAssetsPrevious(), 6_500_000)
                        && money(wv.getValue().statement().getTotalLiabilitiesPrevious(), 800_000) && !wv.getValue().firstTimeFiler(), wv);
        check("UC6 Ali TY2027 balanced", wv.isOk() && wv.getValue().reconciliation().isBalanced(), wv);

        String aliReturn = wv.getValue().returnId();
        AssetLedgerController ledger = new AssetLedgerController(ctx);
        Result<LedgerView> lv = ledger.openAssetLedger(aliReturn);
        check("UC4 ledger total 8,000,000 in 4 groups", lv.isOk() && money(lv.getValue().total(), 8_000_000)
                && lv.getValue().assetsByCategory().size() == 4, lv);
        check("UC4 value 0 -> INVALID_VALUE",
                code(ledger.addAsset(AssetCategory.CASH, "Zero", BigDecimal.ZERO, Dates.today()), "INVALID_VALUE"), "");
        check("UC4 tomorrow -> FUTURE_DATE",
                code(ledger.addAsset(AssetCategory.CASH, "Later", Money.of(10), Dates.today().plusDays(1)), "FUTURE_DATE"), "");
        Result<LedgerView> added = ledger.addAsset(AssetCategory.CASH, "Smoke test cash", Money.of(50_000), Dates.today());
        check("UC4 add cash 50,000 -> total 8,050,000", added.isOk() && money(added.getValue().total(), 8_050_000), added);
        check("UC4 variance now +50,000", added.isOk() && money(added.getValue().reconciliation().getVariance(), 50_000), added);
        check("UC4 same asset again -> POSSIBLE_DUPLICATE",
                code(ledger.addAsset(AssetCategory.CASH, "Smoke test cash", Money.of(50_000), Dates.today()), "POSSIBLE_DUPLICATE"), "");
        ledger.cancelDuplicate();
        String newId = null;
        for (Asset a : added.getValue().assetsByCategory().get(AssetCategory.CASH)) {
            if (a.getDescription().equals("Smoke test cash")) {
                newId = a.getAssetId();
            }
        }
        Result<LedgerView> deleted = ledger.deleteAsset(newId);
        check("UC4 delete it -> variance back to 0.00", deleted.isOk()
                && deleted.getValue().reconciliation().isBalanced() && money(deleted.getValue().total(), 8_000_000), deleted);
        ReconciliationController aliRc = new ReconciliationController(ctx);
        aliRc.reconcile(aliReturn);
        check("UC6 carried-forward opening balance cannot be typed",
                code(aliRc.updateFigure(ReconciliationController.PREV_ASSETS, Money.of(1)), "INVALID_FIELDS"), "");
        ctx.logout();

        login(UserRole.TAXPAYER, "61101-3333333-3");
        String saraReturn = returnIdOf("61101-3333333-3", 2026);
        ReconciliationController rc = new ReconciliationController(ctx);
        Result<ReconciliationResult> sara = rc.reconcile(saraReturn);
        check("UC6 Sara variance +500,000", sara.isOk() && money(sara.getValue().getVariance(), 500_000), sara);
        check("UC6 Sara suggestion about undeclared inflows",
                sara.isOk() && sara.getValue().getSuggestion().contains("undeclared inflows"), sara);
        Result<ReconciliationResult> fixed = rc.updateFigure(ReconciliationController.EXPENSES, Money.of(500_000));
        check("UC6 Sara expenses 500,000 -> balanced", fixed.isOk() && fixed.getValue().isBalanced(), fixed);
        Result<ReconciliationResult> back = rc.updateFigure(ReconciliationController.EXPENSES, Money.of(1_000_000));
        check("UC6 Sara back to +500,000 (saved unbalanced)", back.isOk() && money(back.getValue().getVariance(), 500_000)
                && !ctx.getWealthDAO().findStatement(saraReturn).isBalanced(), back);
        ctx.logout();
    }

    // ---------------------------------------------------------------- 5. UC7

    private static void uc7Submit() {
        System.out.println("\n== 5. UC7 Submit");
        login(UserRole.TAXPAYER, "35202-1111111-1");
        String aliReturn = returnIdOf("35202-1111111-1", 2027);
        SubmitReturnController c = new SubmitReturnController(ctx);
        Result<ReturnSummary> summary = c.submitReturn(aliReturn);
        check("UC7 Ali TY2027 passes checks (balanced)", summary.isOk(), summary);
        check("UC7 declaration not ticked -> CANCELLED", code(c.confirmSubmission(false), "CANCELLED"), "");
        Result<SubmissionAck> ack = c.confirmSubmission(true);
        check("UC7 Ali TY2027 Submitted, ATL FILER, PSID offered", ack.isOk()
                && ack.getValue().newAtlStatus() == AtlStatus.FILER && ack.getValue().canGeneratePsid()
                && money(ack.getValue().netPayable(), 66_000), ack);
        check("UC7 stored state Submitted",
                "Submitted".equals(ctx.getTaxReturnDAO().findById(aliReturn).getStateName()), "");
        check("UC7 second submit -> NOT_DRAFT", code(new SubmitReturnController(ctx).submitReturn(aliReturn), "NOT_DRAFT"), "");
        check("UC7 acknowledgement PDF", c.exportAcknowledgement().isOk(), "");
        check("UC3 submitted return opens read-only",
                !new FileReturnController(ctx).openForm114(2027).getValue().editable(), "");
        AssetLedgerController locked = new AssetLedgerController(ctx);
        locked.openAssetLedger(aliReturn);
        check("UC4 submitted ledger -> NOT_EDITABLE",
                code(locked.addAsset(AssetCategory.CASH, "x", Money.of(1), Dates.today()), "NOT_EDITABLE"), "");
        ctx.logout();

        login(UserRole.TAXPAYER, "61101-3333333-3");
        check("UC7 Sara -> NOT_BALANCED", code(new SubmitReturnController(ctx)
                .submitReturn(returnIdOf("61101-3333333-3", 2026)), "NOT_BALANCED"), "");
        ctx.logout();
    }

    // ---------------------------------------------------------------- 6-7. UC8, UC9

    private static void uc8and9PsidAndPay() {
        System.out.println("\n== 6. UC8 PSID");
        login(UserRole.TAXPAYER, "35202-1111111-1");
        PsidController ali = new PsidController(ctx);
        ali.selectReturn(returnIdOf("35202-1111111-1", 2027));
        Result<PaymentSlip> aliSlip = ali.generatePsid();
        check("UC8 Ali TY2027 slip 66,000 with 17-digit PSID", aliSlip.isOk()
                && money(aliSlip.getValue().getAmountDue(), 66_000) && aliSlip.getValue().getPsidNumber().matches("[1-9]\\d{16}"), aliSlip);
        ctx.logout();

        login(UserRole.TAXPAYER, "37405-2222222-2");
        PsidController noor = new PsidController(ctx);
        noor.selectReturn(returnIdOf("37405-2222222-2", 2026));
        Result<PaymentSlip> noorSlip = noor.generatePsid();
        check("UC8 Noor TY2026 slip 10,000 UNPAID", noorSlip.isOk() && money(noorSlip.getValue().getAmountDue(), 10_000)
                && !noorSlip.getValue().isPaid(), noorSlip);
        Result<PaymentSlip> dup = noor.generatePsid();
        check("UC8 generate again -> UNPAID_EXISTS", code(dup, "UNPAID_EXISTS") && dup.getValue() != null, dup);
        Result<PaymentSlip> reuse = noor.reuseExisting();
        check("UC8 reuse existing slip", reuse.isOk()
                && reuse.getValue().getPsidNumber().equals(noorSlip.getValue().getPsidNumber()), reuse);
        check("UC8 slip PDF", noor.exportSlipPdf(noorSlip.getValue().getPsidNumber()).isOk(), "");
        ctx.logout();

        login(UserRole.TAXPAYER, "61101-3333333-3");
        PsidController sara = new PsidController(ctx);
        sara.selectReturn(returnIdOf("61101-3333333-3", 2026));
        check("UC8 Draft return -> NOT_SUBMITTED", code(sara.generatePsid(), "NOT_SUBMITTED"), "");
        ctx.logout();

        System.out.println("\n== 7. UC9 Pay");
        login(UserRole.TAXPAYER, "37405-2222222-2");
        PaymentController pay = new PaymentController(ctx);
        String noorPsid = noorSlip.getValue().getPsidNumber();
        check("UC9 Pay Now offers methods", pay.payNow(noorPsid).isOk(), "");
        Result<CprReceipt> cpr = pay.confirmPayment(PaymentMethod.ONLINE_BANKING);
        check("UC9 Noor paid, CPR + 12 digits", cpr.isOk() && cpr.getValue().getCprNumber().matches("CPR\\d{12}"), cpr);
        check("UC9 stored PAID", ctx.getPaymentSlipDAO().findByPsid(noorPsid).isPaid(), "");
        check("UC9 CPR PDF", pay.downloadCpr().isOk(), "");
        Result<?> again = new PaymentController(ctx).payNow(noorPsid);
        check("UC9 pay again -> ALREADY_PAID with CPR", code(again, "ALREADY_PAID") && again.getValue() != null, again);
        ctx.logout();

        login(UserRole.TAXPAYER, "35202-1111111-1");
        PaymentController aliPay = new PaymentController(ctx);
        aliPay.payNow(aliSlip.getValue().getPsidNumber());
        check("UC9 Ali pays via ATM (66,000 under limit)", aliPay.confirmPayment(PaymentMethod.ATM).isOk(), "");
        ctx.logout();
    }

    // ---------------------------------------------------------------- 8. UC10

    private static void uc10Clients() {
        System.out.println("\n== 8. UC10 Clients");
        Session s = login(UserRole.CONSULTANT, "35201-5555555-5");
        ClientPortfolioController c = new ClientPortfolioController(ctx);
        Result<List<ClientRow>> list = c.openClients();
        check("UC10 Hassan sees 3 clients", list.isOk() && list.getValue().size() == 3, list);
        check("UC10 taxpayer work without a client -> NO_CLIENT_SELECTED",
                code(new FileReturnController(ctx).openForm114(2027), "NO_CLIENT_SELECTED"), "");
        check("UC10 unknown CNIC -> NOT_FOUND", code(c.addClient("12345-1234567-1"), "NOT_FOUND"), "");
        var masked = c.addClient("42101-4444444-4");
        check("UC10 find Bilal (masked CNIC)", masked.isOk() && masked.getValue().partlyMaskedCnic().contains("*"), masked);
        check("UC10 confirm Bilal", c.confirmClient(true).isOk(), "");
        check("UC10 now 4 clients", c.openClients().getValue().size() == 4, "");
        check("UC10 add Bilal again -> ALREADY_LINKED", code(c.addClient("42101-4444444-4"), "ALREADY_LINKED"), "");

        Taxpayer ali = ctx.getUserDAO().findTaxpayerByCnicOrNtn("1234561-3");
        Result<Session> open = c.openClient(ali.getUserId());
        check("UC10 open Ali -> effective taxpayer is Ali", open.isOk()
                && ali.getUserId().equals(s.getEffectiveTaxpayerId()), open);
        check("UC10 consultant works on Ali's Form 114", new FileReturnController(ctx).openForm114(2027).isOk(), "");
        c.exitClient();

        Taxpayer bilal = ctx.getUserDAO().findTaxpayerByCnicOrNtn("42101-4444444-4");
        check("UC10 remove Bilal", c.removeClient(bilal.getUserId(), true).isOk(), "");
        check("UC10 Bilal's account intact", ctx.getUserDAO().findTaxpayerById(bilal.getUserId()) != null
                && c.openClients().getValue().size() == 3, "");
        check("UC10 open a non-client -> NOT_LINKED", code(c.openClient(bilal.getUserId()), "NOT_LINKED"), "");
        ctx.logout();

        login(UserRole.TAXPAYER, "35202-1111111-1");
        check("UC10 taxpayer calling portfolio -> FORBIDDEN",
                code(new ClientPortfolioController(ctx).openClients(), "FORBIDDEN"), "");
        ctx.logout();
    }

    // ---------------------------------------------------------------- 9-10. UC11, UC12

    private static void uc11and12Audit() {
        System.out.println("\n== 9. UC11 Flag for audit");
        login(UserRole.FBR_OFFICER, "61101-6666666-6");
        FlagAuditController flag = new FlagAuditController(ctx);
        Result<TaxpayerReturns> search = flag.searchTaxpayer("35202-1111111-1");
        check("UC11 search Ali by CNIC lists submitted returns", search.isOk() && search.getValue().returns().size() == 2, search);
        check("UC11 search by NTN works", flag.searchTaxpayer("1234561-3").isOk(), "");
        check("UC11 search Bilal -> NOTHING_TO_AUDIT", code(flag.searchTaxpayer("42101-4444444-4"), "NOTHING_TO_AUDIT"), "");

        String ali2026 = returnIdOf("35202-1111111-1", 2026);
        String ali2027 = returnIdOf("35202-1111111-1", 2027);
        check("UC11 review view loads", flag.selectReturn(ali2026).isOk(), "");
        check("UC11 empty reason -> REASON_REQUIRED", code(flag.flagForAudit(ali2026, "  ", "x"), "REASON_REQUIRED"), "");
        check("UC11 flag Ali TY2026", flag.flagForAudit(ali2026, "Unexplained increase in bank balance",
                "Wealth statement - bank balance").isOk(), "");
        check("UC11 state Under Audit", "Under Audit".equals(ctx.getTaxReturnDAO().findById(ali2026).getStateName()), "");
        check("UC11 flag again -> WRONG_STATE", code(flag.flagForAudit(ali2026, "again", "x"), "WRONG_STATE"), "");
        ctx.logout();

        login(UserRole.TAXPAYER, "35202-1111111-1");
        check("UC11 taxpayer calling FlagAudit -> FORBIDDEN",
                code(new FlagAuditController(ctx).searchTaxpayer("1234561-3"), "FORBIDDEN"), "");
        ctx.logout();

        System.out.println("\n== 10. UC12 Issue notice");
        login(UserRole.FBR_OFFICER, "61101-6666666-6");
        AuditNoticeController n = new AuditNoticeController(ctx);
        check("UC12 open Section 177 form", n.issueNotice(ali2026, NoticeSection.SECTION_177).isOk(), "");
        check("UC12 past deadline -> INVALID_FIELDS", code(n.submitNoticeDetails("Wealth statement - bank balance",
                "Unexplained increase", Dates.today()), "INVALID_FIELDS"), "");
        Result<AuditNotice> preview = n.submitNoticeDetails("Wealth statement - bank balance", "Unexplained increase",
                Dates.today().plusDays(14));
        check("UC12 preview mentions Section 177", preview.isOk() && preview.getValue().render().contains("Section 177"), preview);
        Result<AuditNotice> issued = n.confirmIssue(true);
        check("UC12 notice issued", issued.isOk(), issued);
        check("UC12 return Notice Issued", "Notice Issued".equals(ctx.getTaxReturnDAO().findById(ali2026).getStateName()), "");
        check("UC12 notice PDF", n.exportNotice(issued.getValue().getNoticeId()).isOk(), "");
        check("UC12 Section 122 on non-flagged return -> WRONG_STATE",
                code(new AuditNoticeController(ctx).issueNotice(ali2027, NoticeSection.SECTION_122), "WRONG_STATE"), "");
        check("UC12 officer sees issued notices", n.listNoticesIssued().getValue().size() == 1, "");
        ctx.logout();

        login(UserRole.TAXPAYER, "35202-1111111-1");
        Result<List<AuditNotice>> mine = new AuditNoticeController(ctx).listNoticesForTaxpayer();
        check("UC12 Ali sees the notice", mine.isOk() && mine.getValue().size() == 1, mine);
        ctx.logout();

        login(UserRole.CONSULTANT, "35201-5555555-5");
        ClientPortfolioController cp = new ClientPortfolioController(ctx);
        cp.openClient(ctx.getUserDAO().findTaxpayerByCnicOrNtn("1234561-3").getUserId());
        check("UC12 Hassan with Ali open sees the notice",
                new AuditNoticeController(ctx).listNoticesForTaxpayer().getValue().size() == 1, "");
        ctx.logout();
    }
}
