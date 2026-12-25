package com.fiscalis.dao.mysql;

import com.fiscalis.dao.ClientLinkDAO;
import com.fiscalis.dao.PaymentSlipDAO;
import com.fiscalis.dao.TaxConfigDAO;
import com.fiscalis.dao.TaxReturnDAO;
import com.fiscalis.dao.UserDAO;
import com.fiscalis.dao.WealthDAO;
import com.fiscalis.document.DocumentFactory;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.domain.AssetCategory;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.ConsultantClient;
import com.fiscalis.domain.FbrOfficer;
import com.fiscalis.domain.IncomeCodes;
import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.domain.PaymentStatus;
import com.fiscalis.domain.TaxConsultant;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.domain.WealthFigures;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.domain.WithholdingCodes;
import com.fiscalis.tax.TaxCalculator;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.tax.TaxStrategyFactory;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.PasswordHasher;
import com.fiscalis.wealth.ReconciliationResult;
import com.fiscalis.wealth.WealthReconciler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Inserts the demo data of docs/DB_NOTES.md section 5. It uses the real domain classes, the tax
 * factory and the reconciler, and saves through the DAOs, so seeding also exercises them.
 * All passwords are "Fiscalis@123".
 */
public class DemoDataSeeder {

    public static final String DEMO_PASSWORD = "Fiscalis@123";

    private final UserDAO userDAO;
    private final TaxReturnDAO returnDAO;
    private final WealthDAO wealthDAO;
    private final PaymentSlipDAO slipDAO;
    private final ClientLinkDAO linkDAO;
    private final TaxConfigDAO configDAO;
    private final PasswordHasher hasher = new PasswordHasher();
    private final TaxStrategyFactory factory = new TaxStrategyFactory();
    private final WealthReconciler reconciler = new WealthReconciler();
    private final DocumentFactory documentFactory = new DocumentFactory();

    public DemoDataSeeder(ConnectionProvider provider) {
        this.userDAO = new MySqlUserDAO(provider);
        this.returnDAO = new MySqlTaxReturnDAO(provider);
        this.wealthDAO = new MySqlWealthDAO(provider);
        this.slipDAO = new MySqlPaymentSlipDAO(provider);
        this.linkDAO = new MySqlClientLinkDAO(provider);
        this.configDAO = new MySqlTaxConfigDAO(provider);
    }

    public void seed() {
        Taxpayer ali = taxpayer("3520211111111", "Ali Raza", "ali@example.com", "1234561-3",
                TaxpayerCategory.SALARIED, AtlStatus.FILER, "House 21, Street 5, Bahria Town, Lahore", "03001234567");
        Taxpayer noor = taxpayer("3740522222222", "Noor Fatima", "noor@example.com", "2345672-5",
                TaxpayerCategory.IT_FREELANCE_EXPORT, AtlStatus.FILER, "Flat 4, F-11 Markaz, Islamabad", "03011234567");
        Taxpayer sara = taxpayer("6110133333333", "Sara Khan", "sara@example.com", "3456783-8",
                TaxpayerCategory.BUSINESS, AtlStatus.NON_FILER, "Shop 9, Saddar, Rawalpindi", "03021234567");
        taxpayer("4210144444444", "Bilal Ahmed", "bilal@example.com", null, null, AtlStatus.NON_FILER, null, null);

        TaxConsultant hassan = new TaxConsultant(id(), "3520155555555", "Hassan Mirza", "hassan@example.com",
                hasher.hash(DEMO_PASSWORD), 0, null, "Mirza & Associates");
        userDAO.save(hassan);
        FbrOfficer imran = new FbrOfficer(id(), "6110166666666", "Imran Siddiqui", "imran@example.com",
                hasher.hash(DEMO_PASSWORD), 0, null, "FBR-0042", "Assistant Commissioner Inland Revenue");
        userDAO.save(imran);

        seedAli2026(ali);
        seedAli2027(ali);
        seedNoor2026(noor);
        seedSara2026(sara);

        LocalDateTime linked = LocalDateTime.of(2026, 7, 1, 9, 0);
        linkDAO.save(new ConsultantClient(hassan.getUserId(), ali.getUserId(), linked));
        linkDAO.save(new ConsultantClient(hassan.getUserId(), noor.getUserId(), linked));
        linkDAO.save(new ConsultantClient(hassan.getUserId(), sara.getUserId(), linked));
    }

    private Taxpayer taxpayer(String cnic, String name, String email, String ntn, TaxpayerCategory category,
                              AtlStatus atl, String address, String mobile) {
        Taxpayer t = new Taxpayer(id(), cnic, name, email, hasher.hash(DEMO_PASSWORD), 0, null,
                ntn, category, atl, address, mobile);
        userDAO.save(t);
        return t;
    }

    private void seedAli2026(Taxpayer ali) {
        TaxReturn r = ali.startReturn(2026);
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr(2_000_000));
        r.addIncome(IncomeCodes.SALARY_ALLOWANCES, pkr(400_000));
        r.addWithholding(WithholdingCodes.SALARY_TAX_DEDUCTED, pkr(150_000));
        calculate(r, true, LocalDate.of(2026, 9, 15));
        returnDAO.save(r);

        WealthStatement ws = r.getOrCreateWealthStatement(new WealthFigures(pkr(5_000_000), pkr(500_000)));
        ws.setLiabilities(pkr(800_000));
        ws.setPersonalExpenses(pkr(1_200_000));
        ws.getLedger().addAsset(AssetCategory.PROPERTY, "House, Bahria Town", pkr(4_000_000), LocalDate.of(2019, 3, 10));
        ws.getLedger().addAsset(AssetCategory.VEHICLE, "Honda Civic 2020", pkr(1_500_000), LocalDate.of(2020, 8, 20));
        ws.getLedger().addAsset(AssetCategory.BANK_ACCOUNT, "HBL savings", pkr(900_000), LocalDate.of(2023, 1, 5));
        ws.getLedger().addAsset(AssetCategory.CASH, "Cash at home", pkr(100_000), LocalDate.of(2026, 6, 30));
        reconcileAndSave(ws, r);

        submit(r, ali, LocalDateTime.of(2026, 9, 15, 10, 30));

        PaymentSlip slip = new PaymentSlip(id(), LocalDateTime.of(2026, 9, 15, 10, 35), "10202609150001234",
                r.getNetPayable(), LocalDate.of(2026, 9, 30), r.getReturnId(), ali.getNtn(), 2026, PaymentStatus.UNPAID);
        slipDAO.save(slip);
        slip.markPaid(LocalDateTime.of(2026, 9, 16, 11, 5));
        slip.recordPaymentDetails(PaymentMethod.ONLINE_BANKING, "GW2026091601");
        slipDAO.savePayment(slip, documentFactory.createCprReceipt(slip));
    }

    private void seedAli2027(Taxpayer ali) {
        TaxReturn r = ali.startReturn(2027);
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr(2_300_000));
        r.addIncome(IncomeCodes.SALARY_ALLOWANCES, pkr(400_000));
        r.addWithholding(WithholdingCodes.SALARY_TAX_DEDUCTED, pkr(150_000));
        calculate(r, ali.isFiler(), Dates.today());
        returnDAO.save(r);

        WealthStatement ws = r.getOrCreateWealthStatement(wealthDAO.findPreviousClosing(ali.getUserId(), 2027));
        ws.setLiabilities(pkr(900_000));
        ws.setPersonalExpenses(pkr(1_300_000));
        ws.getLedger().addAsset(AssetCategory.PROPERTY, "House, Bahria Town", pkr(4_000_000), LocalDate.of(2019, 3, 10));
        ws.getLedger().addAsset(AssetCategory.PROPERTY, "Plot, DHA Phase 2", pkr(500_000), LocalDate.of(2026, 8, 12));
        ws.getLedger().addAsset(AssetCategory.VEHICLE, "Honda Civic 2020", pkr(1_500_000), LocalDate.of(2020, 8, 20));
        ws.getLedger().addAsset(AssetCategory.VEHICLE, "Honda CD70 motorcycle", pkr(300_000), LocalDate.of(2026, 9, 3));
        ws.getLedger().addAsset(AssetCategory.BANK_ACCOUNT, "HBL savings", pkr(1_500_000), LocalDate.of(2023, 1, 5));
        ws.getLedger().addAsset(AssetCategory.CASH, "Cash at home", pkr(200_000), LocalDate.of(2026, 10, 1));
        reconcileAndSave(ws, r);
    }

    private void seedNoor2026(Taxpayer noor) {
        TaxReturn r = noor.startReturn(2026);
        r.addIncome(IncomeCodes.EXPORT_RECEIPTS, pkr(6_000_000));
        r.addWithholding(WithholdingCodes.OTHER_WITHHOLDING, pkr(5_000));
        calculate(r, true, LocalDate.of(2026, 9, 28));
        returnDAO.save(r);

        WealthStatement ws = r.getOrCreateWealthStatement(new WealthFigures(pkr(4_000_000), Money.ZERO));
        ws.setLiabilities(Money.ZERO);
        ws.setPersonalExpenses(pkr(2_500_000));
        ws.getLedger().addAsset(AssetCategory.PROPERTY, "Flat, Islamabad", pkr(5_000_000), LocalDate.of(2021, 4, 2));
        ws.getLedger().addAsset(AssetCategory.VEHICLE, "Suzuki Swift", pkr(1_500_000), LocalDate.of(2022, 7, 11));
        ws.getLedger().addAsset(AssetCategory.BANK_ACCOUNT, "Meezan current", pkr(900_000), LocalDate.of(2024, 2, 14));
        ws.getLedger().addAsset(AssetCategory.CASH, "Cash at home", pkr(100_000), LocalDate.of(2026, 6, 30));
        reconcileAndSave(ws, r);

        submit(r, noor, LocalDateTime.of(2026, 9, 28, 16, 45));
    }

    private void seedSara2026(Taxpayer sara) {
        TaxReturn r = sara.startReturn(2026);
        r.addIncome(IncomeCodes.BUSINESS_RECEIPTS, pkr(3_000_000));
        r.addWithholding(WithholdingCodes.BANK_PROFIT, pkr(20_000));
        r.addWithholding(WithholdingCodes.UTILITY_BILLS, pkr(10_000));
        calculate(r, sara.isFiler(), Dates.today());
        returnDAO.save(r);

        WealthStatement ws = r.getOrCreateWealthStatement(new WealthFigures(pkr(8_000_000), pkr(1_000_000)));
        ws.setLiabilities(pkr(1_500_000));
        ws.setPersonalExpenses(pkr(1_000_000));
        ws.getLedger().addAsset(AssetCategory.PROPERTY, "Shop, Saddar", pkr(7_000_000), LocalDate.of(2018, 5, 20));
        ws.getLedger().addAsset(AssetCategory.VEHICLE, "Toyota Corolla", pkr(2_500_000), LocalDate.of(2021, 9, 9));
        ws.getLedger().addAsset(AssetCategory.BANK_ACCOUNT, "UBL business", pkr(1_200_000), LocalDate.of(2023, 11, 30));
        ws.getLedger().addAsset(AssetCategory.CASH, "Cash in shop", pkr(300_000), LocalDate.of(2026, 6, 30));
        reconcileAndSave(ws, r);   // +500,000 gap, saved as unbalanced
    }

    private void calculate(TaxReturn r, boolean filer, LocalDate asOf) {
        TaxRateConfig cfg = configDAO.getConfig(r.getTaxYear());
        int daysLate = r.getDaysLate(cfg.getFilingDeadline(), asOf);
        TaxCalculator calc = factory.createCalculator(r.getIncomeSourceType(), cfg, filer, daysLate, r.getTaxCredits());
        r.calculateLiability(calc);
    }

    private void reconcileAndSave(WealthStatement ws, TaxReturn r) {
        ws.recalculateTotals();
        ReconciliationResult result = reconciler.reconcile(ws, r.getDeclaredInflows());
        ws.markReconciled(result.getVariance(), result.isBalanced());
        wealthDAO.save(ws);
    }

    private void submit(TaxReturn r, Taxpayer t, LocalDateTime when) {
        r.recordFilerStatus(t.isFiler());
        r.submit();
        r.restoreSubmissionDate(when);
        t.updateAtlStatus(r);
        returnDAO.saveSubmission(r, t);
    }

    private static String id() {
        return UUID.randomUUID().toString();
    }

    private static BigDecimal pkr(long rupees) {
        return Money.of(rupees);
    }
}
