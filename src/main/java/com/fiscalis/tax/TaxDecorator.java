package com.fiscalis.tax;

import com.fiscalis.domain.TaxLine;
import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.util.List;

/**
 * Wraps another calculator and adds exactly one adjustment to its result.
 * Pattern: Decorator (abstract decorator). GRASP: High Cohesion (one adjustment per class).
 */
public abstract class TaxDecorator implements TaxCalculator {

    protected final TaxCalculator wrapped;

    protected TaxDecorator(TaxCalculator wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public BigDecimal calculate(BigDecimal taxableIncome) {
        BigDecimal base = wrapped.calculate(taxableIncome);
        if (!appliesTo(taxableIncome)) {
            return base;
        }
        return Money.scale(base.add(adjustment(base)));
    }

    /** The base method name does not change when adjustments are added. */
    @Override
    public String describe() {
        return wrapped.describe();
    }

    @Override
    public List<TaxLine> breakdown(BigDecimal taxableIncome) {
        List<TaxLine> lines = wrapped.breakdown(taxableIncome);
        if (appliesTo(taxableIncome)) {
            BigDecimal running = wrapped.calculate(taxableIncome);
            lines.add(new TaxLine(label(), Money.scale(adjustment(running))));
        }
        return lines;
    }

    /** Hook: decorators that only apply above a threshold override this. */
    protected boolean appliesTo(BigDecimal taxableIncome) {
        return true;
    }

    /** Amount to add to the running tax (negative for credits). */
    protected abstract BigDecimal adjustment(BigDecimal runningTax);

    protected abstract String label();
}
