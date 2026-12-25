package com.fiscalis.tax;

import com.fiscalis.util.Money;

import java.math.BigDecimal;

/** One row of a slab table: tax = fixedAmount + ratePercent% of the income above lowerBound. */
public class TaxSlab {

    private final BigDecimal lowerBound;
    private final BigDecimal upperBound;   // null = no upper limit
    private final BigDecimal fixedAmount;
    private final BigDecimal ratePercent;

    public TaxSlab(BigDecimal lowerBound, BigDecimal upperBound, BigDecimal fixedAmount, BigDecimal ratePercent) {
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.fixedAmount = fixedAmount;
        this.ratePercent = ratePercent;
    }

    public boolean covers(BigDecimal income) {
        return upperBound == null || income.compareTo(upperBound) <= 0;
    }

    public BigDecimal taxFor(BigDecimal income) {
        BigDecimal excess = income.subtract(lowerBound);
        return Money.scale(fixedAmount.add(Money.percentOf(excess, ratePercent)));
    }

    public BigDecimal getLowerBound() { return lowerBound; }
    public BigDecimal getUpperBound() { return upperBound; }
    public BigDecimal getFixedAmount() { return fixedAmount; }
    public BigDecimal getRatePercent() { return ratePercent; }
}
