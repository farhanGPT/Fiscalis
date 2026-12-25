package com.fiscalis.tax;

import com.fiscalis.domain.TaxLine;

import java.math.BigDecimal;
import java.util.List;

/**
 * Calculates tax on taxable income.
 * Pattern: Strategy (strategy interface) and Decorator (component interface).
 * GRASP: Low Coupling (TaxReturn only knows this interface).
 */
public interface TaxCalculator {

    BigDecimal calculate(BigDecimal taxableIncome);

    /** Short name of the base method, e.g. "Salaried slabs TY2027". */
    String describe();

    /** The base tax line plus one line per decorator that applied. */
    List<TaxLine> breakdown(BigDecimal taxableIncome);
}
