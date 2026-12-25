package com.fiscalis.tax;

import com.fiscalis.util.Money;

import java.math.BigDecimal;

/**
 * Adds a percentage of the running tax when income is above a threshold.
 * Pattern: Decorator (concrete decorator). Used twice: high-income surcharge and non-filer surcharge.
 */
public class SurchargeDecorator extends TaxDecorator {

    private final String label;
    private final BigDecimal ratePercent;
    private final BigDecimal thresholdIncome;

    public SurchargeDecorator(TaxCalculator wrapped, String label, BigDecimal ratePercent, BigDecimal thresholdIncome) {
        super(wrapped);
        this.label = label;
        this.ratePercent = ratePercent;
        this.thresholdIncome = thresholdIncome;
    }

    @Override
    protected boolean appliesTo(BigDecimal taxableIncome) {
        return taxableIncome.compareTo(thresholdIncome) > 0;
    }

    @Override
    protected BigDecimal adjustment(BigDecimal runningTax) {
        return Money.percentOf(runningTax, ratePercent);
    }

    @Override
    protected String label() {
        return label;
    }
}
