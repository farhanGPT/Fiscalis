package com.fiscalis.tax;

import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * All rates of one Finance Act year, loaded from MySQL (never hard-coded).
 * GRASP: Information Expert (it owns the slabs, so it applies them).
 */
public class TaxRateConfig {

    public static final String SALARIED = "SALARIED";
    public static final String NON_SALARIED = "NON_SALARIED";

    private final int taxYear;
    private final BigDecimal exportRate;
    private final BigDecimal surchargeThreshold;
    private final BigDecimal surchargeRateSalaried;
    private final BigDecimal surchargeRateNonSalaried;
    private final BigDecimal nonFilerSurchargeRate;
    private final BigDecimal latePenaltyPerDay;
    private final BigDecimal latePenaltyCapPercent;
    private final BigDecimal latePenaltyMinimum;
    private final LocalDate filingDeadline;
    private final List<TaxSlab> salariedSlabs = new ArrayList<>();
    private final List<TaxSlab> nonSalariedSlabs = new ArrayList<>();

    public TaxRateConfig(int taxYear, BigDecimal exportRate, BigDecimal surchargeThreshold,
                         BigDecimal surchargeRateSalaried, BigDecimal surchargeRateNonSalaried,
                         BigDecimal nonFilerSurchargeRate, BigDecimal latePenaltyPerDay,
                         BigDecimal latePenaltyCapPercent, BigDecimal latePenaltyMinimum, LocalDate filingDeadline) {
        this.taxYear = taxYear;
        this.exportRate = exportRate;
        this.surchargeThreshold = surchargeThreshold;
        this.surchargeRateSalaried = surchargeRateSalaried;
        this.surchargeRateNonSalaried = surchargeRateNonSalaried;
        this.nonFilerSurchargeRate = nonFilerSurchargeRate;
        this.latePenaltyPerDay = latePenaltyPerDay;
        this.latePenaltyCapPercent = latePenaltyCapPercent;
        this.latePenaltyMinimum = latePenaltyMinimum;
        this.filingDeadline = filingDeadline;
    }

    /** Slabs must be added in ascending order of lower bound. */
    public void addSlab(String slabType, TaxSlab slab) {
        if (SALARIED.equals(slabType)) {
            salariedSlabs.add(slab);
        } else {
            nonSalariedSlabs.add(slab);
        }
    }

    public List<TaxSlab> getSlabs() {
        List<TaxSlab> all = new ArrayList<>(salariedSlabs);
        all.addAll(nonSalariedSlabs);
        return all;
    }

    public List<TaxSlab> getSlabs(String slabType) {
        return SALARIED.equals(slabType) ? salariedSlabs : nonSalariedSlabs;
    }

    /** Finds the first slab that covers the income and applies it. Income of zero or less pays nothing. */
    public BigDecimal calculateSlabTax(String slabType, BigDecimal income) {
        if (income == null || income.signum() <= 0) {
            return Money.ZERO;
        }
        for (TaxSlab slab : getSlabs(slabType)) {
            if (slab.covers(income)) {
                return slab.taxFor(income);
            }
        }
        return Money.ZERO;
    }

    public int getTaxYear() { return taxYear; }
    public BigDecimal getExportRate() { return exportRate; }
    public BigDecimal getSurchargeThreshold() { return surchargeThreshold; }
    public BigDecimal getSurchargeRateSalaried() { return surchargeRateSalaried; }
    public BigDecimal getSurchargeRateNonSalaried() { return surchargeRateNonSalaried; }
    public BigDecimal getNonFilerSurchargeRate() { return nonFilerSurchargeRate; }
    public BigDecimal getLatePenaltyPerDay() { return latePenaltyPerDay; }
    public BigDecimal getLatePenaltyCapPercent() { return latePenaltyCapPercent; }
    public BigDecimal getLatePenaltyMinimum() { return latePenaltyMinimum; }
    public LocalDate getFilingDeadline() { return filingDeadline; }
}
