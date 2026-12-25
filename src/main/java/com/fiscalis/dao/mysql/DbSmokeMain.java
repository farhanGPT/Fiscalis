package com.fiscalis.dao.mysql;

import com.fiscalis.domain.TaxLine;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.tax.TaxStrategyFactory;
import com.fiscalis.util.Money;
import com.fiscalis.wealth.ReconciliationResult;
import com.fiscalis.wealth.WealthReconciler;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Phase 2 console check: creates the schema (seeding once), then reads the demo figures back.
 * Run twice: the numbers and the row counts must be the same both times.
 * mvn -q compile exec:java -Dexec.mainClass=com.fiscalis.dao.mysql.DbSmokeMain [-Dexec.args=--reset]
 */
public class DbSmokeMain {

    public static void main(String[] args) throws SQLException {
        ConnectionProvider provider = new ConnectionProvider();
        SchemaInitializer init = new SchemaInitializer(provider, new DemoDataSeeder(provider));
        if (args.length > 0 && args[0].equals("--reset")) {
            init.reset();
            System.out.println("Database reset and seeded.");
        } else {
            System.out.println("Seeded now: " + init.initialize());
        }

        MySqlUserDAO users = new MySqlUserDAO(provider);
        MySqlTaxReturnDAO returns = new MySqlTaxReturnDAO(provider);
        MySqlWealthDAO wealth = new MySqlWealthDAO(provider);
        MySqlTaxConfigDAO configs = new MySqlTaxConfigDAO(provider);
        WealthReconciler reconciler = new WealthReconciler();

        Taxpayer ali = users.findTaxpayerByCnicOrNtn("35202-1111111-1");
        Taxpayer noor = users.findTaxpayerByCnicOrNtn("2345672-5");
        Taxpayer sara = users.findTaxpayerByCnicOrNtn("61101-3333333-3");

        TaxReturn ali26 = returns.findDraft(ali.getUserId(), 2026);
        System.out.println("Ali TY2026 " + ali26.getStateName() + " net payable: " + ali26.getNetPayable());

        TaxReturn ali27 = returns.findDraft(ali.getUserId(), 2027);
        WealthStatement ali27ws = wealth.findStatement(ali27.getReturnId());
        ReconciliationResult aliRec = reconciler.reconcile(ali27ws, returns.getDeclaredInflows(ali27.getReturnId()));
        System.out.println("Ali TY2027 variance: " + aliRec.getVariance() + " (stored " + ali27ws.getReconciledVariance()
                + ", balanced " + ali27ws.isBalanced() + ", assets " + ali27ws.getLedger().getAssets().size() + ")");

        TaxReturn sara26 = returns.findDraft(sara.getUserId(), 2026);
        WealthStatement saraWs = wealth.findStatement(sara26.getReturnId());
        ReconciliationResult saraRec = reconciler.reconcile(saraWs, returns.getDeclaredInflows(sara26.getReturnId()));
        System.out.println("Sara TY2026 variance: " + Money.formatSignedPkr(saraRec.getVariance())
                + " (" + saraRec.getVariance() + ")");
        System.out.println(saraRec.getBreakdown());
        System.out.println("Suggestion: " + saraRec.getSuggestion());

        TaxRateConfig cfg = configs.getConfig(2026);
        int daysLate = sara26.getDaysLate(cfg.getFilingDeadline(), sara26.getAsOfDate());
        sara26.calculateLiability(new TaxStrategyFactory().createCalculator(sara26.getIncomeSourceType(), cfg,
                sara26.isFilerForCalculation(sara.isFiler()), daysLate, sara26.getTaxCredits()));
        System.out.println("Sara TY2026 tax breakdown:");
        for (TaxLine line : sara26.getSummary().lines()) {
            System.out.println("  " + line.label() + ": " + line.amount());
        }
        System.out.println("  Liability " + sara26.getCalculatedTaxLiability() + ", net payable " + sara26.getNetPayable());

        TaxReturn noor26 = returns.findDraft(noor.getUserId(), 2026);
        System.out.println("Noor TY2026 " + noor26.getStateName() + " net payable: " + noor26.getNetPayable());

        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            for (String table : new String[] {"users", "tax_returns", "asset_ledger", "payment_slips", "consultant_clients"}) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    rs.next();
                    System.out.println("rows " + table + " = " + rs.getInt(1));
                }
            }
        }
    }
}
