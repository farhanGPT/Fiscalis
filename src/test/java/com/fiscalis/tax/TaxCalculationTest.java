package com.fiscalis.tax;

import com.fiscalis.TestConfigs;
import com.fiscalis.domain.TaxLine;
import com.fiscalis.domain.TaxpayerCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static com.fiscalis.TestConfigs.pkr;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Every vector of TAX_RULES.md section 6. */
class TaxCalculationTest {

    private final TaxStrategyFactory factory = new TaxStrategyFactory();

    private BigDecimal tax(TaxpayerCategory c, TaxRateConfig cfg, String income) {
        // filer, on time, no credits: just the strategy (+ high income surcharge if it applies)
        return factory.createCalculator(c, cfg, true, 0, BigDecimal.ZERO).calculate(pkr(income));
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, pkr(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    void salaried2027Vectors() {
        TaxRateConfig cfg = TestConfigs.ty2027();
        assertMoney("0", tax(TaxpayerCategory.SALARIED, cfg, "600000"));
        assertMoney("6000", tax(TaxpayerCategory.SALARIED, cfg, "1200000"));
        assertMoney("116000", tax(TaxpayerCategory.SALARIED, cfg, "2200000"));
        assertMoney("216000", tax(TaxpayerCategory.SALARIED, cfg, "2700000"));
        assertMoney("802000", tax(TaxpayerCategory.SALARIED, cfg, "5000000"));
        assertMoney("1424000", tax(TaxpayerCategory.SALARIED, cfg, "7000000"));
        assertMoney("1774000", tax(TaxpayerCategory.SALARIED, cfg, "8000000"));
    }

    @Test
    void salaried2026Vectors() {
        TaxRateConfig cfg = TestConfigs.ty2026();
        assertMoney("162000", tax(TaxpayerCategory.SALARIED, cfg, "2400000"));
        assertMoney("616000", tax(TaxpayerCategory.SALARIED, cfg, "4100000"));
    }

    @Test
    void salaried2026HighIncomeSurcharge() {
        TaxRateConfig cfg = TestConfigs.ty2026();
        assertMoney("3381000", new SalariedTaxStrategy(cfg).calculate(pkr("12000000")));
        assertMoney("3685290", tax(TaxpayerCategory.SALARIED, cfg, "12000000"));
    }

    @Test
    void business2026Vectors() {
        TaxRateConfig cfg = TestConfigs.ty2026();
        assertMoney("45000", tax(TaxpayerCategory.BUSINESS, cfg, "900000"));
        assertMoney("590000", tax(TaxpayerCategory.BUSINESS, cfg, "3000000"));
        assertMoney("1790000", tax(TaxpayerCategory.BUSINESS, cfg, "6000000"));
    }

    @Test
    void export2026() {
        assertMoney("15000", tax(TaxpayerCategory.IT_FREELANCE_EXPORT, TestConfigs.ty2026(), "6000000"));
    }

    @Test
    void zeroOrNegativeIncomePaysNothing() {
        assertMoney("0", tax(TaxpayerCategory.SALARIED, TestConfigs.ty2027(), "0"));
        assertMoney("0", tax(TaxpayerCategory.BUSINESS, TestConfigs.ty2027(), "-5"));
    }

    @Test
    void saraChainNonFilerAndLate() {
        TaxRateConfig cfg = TestConfigs.ty2026();
        int daysLate = (int) ChronoUnit.DAYS.between(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 11, 24));
        assertEquals(55, daysLate);
        TaxCalculator calc = factory.createCalculator(TaxpayerCategory.BUSINESS, cfg, false, daysLate, BigDecimal.ZERO);
        assertMoney("763000", calc.calculate(pkr("3000000")));

        List<TaxLine> lines = calc.breakdown(pkr("3000000"));
        assertEquals(3, lines.size());
        assertMoney("590000", lines.get(0).amount());
        assertEquals("Non-filer surcharge (20%)", lines.get(1).label());
        assertMoney("118000", lines.get(1).amount());
        assertEquals("Late filing penalty (55 days)", lines.get(2).label());
        assertMoney("55000", lines.get(2).amount());
    }

    @Test
    void latePenaltyUsesMinimumWhenTaxIsSmall() {
        // running tax 6,000: 25% = 1,500, minimum 5,000 -> cap 5,000; 10 days * 1,000 = 10,000 -> 5,000
        TaxCalculator calc = factory.createCalculator(TaxpayerCategory.SALARIED, TestConfigs.ty2027(), true, 10, BigDecimal.ZERO);
        assertMoney("11000", calc.calculate(pkr("1200000")));
    }

    @Test
    void taxCreditNeverBelowZero() {
        TaxCalculator base = new FixedCalculator(pkr("100000"));
        assertMoney("70000", new TaxCreditDecorator(base, pkr("30000")).calculate(pkr("1")));
        assertMoney("0", new TaxCreditDecorator(base, pkr("150000")).calculate(pkr("1")));
    }

    @Test
    void factoryChoosesStrategyByCategory() {
        TaxRateConfig cfg = TestConfigs.ty2027();
        assertEquals("Salaried slabs TY2027", factory.createCalculator(TaxpayerCategory.SALARIED, cfg, true, false).describe());
        assertEquals("Business slabs TY2027", factory.createCalculator(TaxpayerCategory.BUSINESS, cfg, true, false).describe());
        assertEquals("Export 0.25% TY2027", factory.createCalculator(TaxpayerCategory.IT_FREELANCE_EXPORT, cfg, true, false).describe());
    }

    /** Tiny calculator returning a fixed running tax, to test a decorator alone. */
    private static class FixedCalculator implements TaxCalculator {
        private final BigDecimal value;

        FixedCalculator(BigDecimal value) { this.value = value; }

        @Override public BigDecimal calculate(BigDecimal taxableIncome) { return value; }
        @Override public String describe() { return "fixed"; }
        @Override public List<TaxLine> breakdown(BigDecimal taxableIncome) {
            return new java.util.ArrayList<>(List.of(new TaxLine("fixed", value)));
        }
    }
}
