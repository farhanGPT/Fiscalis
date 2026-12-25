package com.fiscalis.domain;

import com.fiscalis.TestConfigs;
import com.fiscalis.tax.TaxStrategyFactory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static com.fiscalis.TestConfigs.pkr;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaxReturnTest {

    @Test
    void aliTy2027Summary() {
        TaxReturn r = new TaxReturn("r", "t", 2027, TaxpayerCategory.SALARIED);
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr("2300000"));
        r.addIncome(IncomeCodes.SALARY_ALLOWANCES, pkr("400000"));
        r.addWithholding(WithholdingCodes.SALARY_TAX_DEDUCTED, pkr("150000"));
        r.calculateLiability(new TaxStrategyFactory().createCalculator(TaxpayerCategory.SALARIED,
                TestConfigs.ty2027(), true, 0, BigDecimal.ZERO));

        ReturnSummary s = r.getSummary();
        assertEquals(0, pkr("2700000").compareTo(s.grossIncome()));
        assertEquals(0, pkr("216000").compareTo(s.calculatedTaxLiability()));
        assertEquals(0, pkr("150000").compareTo(s.withholdingTaxPaid()));
        assertEquals(0, pkr("66000").compareTo(s.netPayable()));
        assertFalse(s.refundable());
        assertEquals("Salaried slabs TY2027", s.strategyName());
    }

    @Test
    void upsertAndZeroRemoves() {
        TaxReturn r = new TaxReturn("r", "t", 2027, TaxpayerCategory.SALARIED);
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr("100"));
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr("200"));
        assertEquals(1, r.getIncomeEntries().size());
        assertEquals(0, pkr("200").compareTo(r.getGrossIncome()));
        r.addIncome(IncomeCodes.SALARY_BASIC, BigDecimal.ZERO);
        assertTrue(r.getIncomeEntries().isEmpty());
    }

    @Test
    void deductionsReduceTaxableButNotInflows() {
        TaxReturn r = new TaxReturn("r", "t", 2027, TaxpayerCategory.BUSINESS);
        r.addIncome(IncomeCodes.BUSINESS_RECEIPTS, pkr("1000000"));
        r.addIncome(IncomeCodes.DEDUCTION_BUSINESS_EXPENSES, pkr("300000"));
        assertEquals(0, pkr("1000000").compareTo(r.getGrossIncome()));
        assertEquals(0, pkr("700000").compareTo(r.getTaxableIncome()));
        assertEquals(0, pkr("1000000").compareTo(r.getDeclaredInflows()));
    }

    @Test
    void changingCategoryDropsEntriesOfOldCategory() {
        TaxReturn r = new TaxReturn("r", "t", 2027, TaxpayerCategory.SALARIED);
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr("100"));
        r.addIncome(IncomeCodes.RENTAL_INCOME, pkr("50"));
        r.setIncomeSourceType(TaxpayerCategory.BUSINESS);
        assertNull(r.getIncomeAmount(IncomeCodes.SALARY_BASIC));
        assertEquals(0, pkr("50").compareTo(r.getIncomeAmount(IncomeCodes.RENTAL_INCOME)));
    }

    @Test
    void refundWhenWithholdingExceedsTax() {
        TaxReturn r = new TaxReturn("r", "t", 2027, TaxpayerCategory.SALARIED);
        r.addIncome(IncomeCodes.SALARY_BASIC, pkr("500000"));
        r.addWithholding(WithholdingCodes.BANK_PROFIT, pkr("1000"));
        r.calculateLiability(new TaxStrategyFactory().createCalculator(TaxpayerCategory.SALARIED,
                TestConfigs.ty2027(), true, 0, BigDecimal.ZERO));
        assertTrue(r.getSummary().refundable());
    }

    @Test
    void daysLate() {
        TaxReturn r = new TaxReturn("r", "t", 2026, TaxpayerCategory.BUSINESS);
        assertEquals(55, r.getDaysLate(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 11, 24)));
        assertEquals(0, r.getDaysLate(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 9, 1)));
    }

    @Test
    void submittingMakesTaxpayerFiler() {
        Taxpayer t = new Taxpayer("t", "1", "A", "a@x", "h", 0, null, "1234567-8",
                TaxpayerCategory.SALARIED, AtlStatus.NON_FILER, null, null);
        TaxReturn r = t.startReturn(2027);
        t.updateAtlStatus(r);
        assertEquals(AtlStatus.NON_FILER, t.getAtlStatus());
        r.submit();
        t.updateAtlStatus(r);
        assertEquals(AtlStatus.FILER, t.getAtlStatus());
    }
}
