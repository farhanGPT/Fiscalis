package com.fiscalis.tax;

import com.fiscalis.util.Money;

import java.math.BigDecimal;

/**
 * Late filing penalty (simulation of Section 182):
 * min(daysLate * perDay, max(capPercent% of running tax, minimum)).
 * Pattern: Decorator (concrete decorator).
 */
public class LateFilingPenaltyDecorator extends TaxDecorator {

    private final int daysLate;
    private final BigDecimal perDay;
    private final BigDecimal capPercent;
    private final BigDecimal minimum;

    public LateFilingPenaltyDecorator(TaxCalculator wrapped, int daysLate, BigDecimal perDay,
                                      BigDecimal capPercent, BigDecimal minimum) {
        super(wrapped);
        this.daysLate = daysLate;
        this.perDay = perDay;
        this.capPercent = capPercent;
        this.minimum = minimum;
    }

    @Override
    protected boolean appliesTo(BigDecimal taxableIncome) {
        return daysLate > 0;
    }

    @Override
    protected BigDecimal adjustment(BigDecimal runningTax) {
        BigDecimal byDays = perDay.multiply(BigDecimal.valueOf(daysLate));
        BigDecimal cap = Money.percentOf(runningTax, capPercent).max(minimum);
        return Money.scale(byDays.min(cap));
    }

    @Override
    protected String label() {
        return "Late filing penalty (" + daysLate + " days)";
    }
}
