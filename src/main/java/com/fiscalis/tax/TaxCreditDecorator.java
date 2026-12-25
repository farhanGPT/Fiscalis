package com.fiscalis.tax;

import com.fiscalis.util.Money;

import java.math.BigDecimal;

/**
 * Subtracts tax credits (donations, pension contributions), never below zero tax.
 * Pattern: Decorator (concrete decorator).
 */
public class TaxCreditDecorator extends TaxDecorator {

    private final BigDecimal creditAmount;

    public TaxCreditDecorator(TaxCalculator wrapped, BigDecimal creditAmount) {
        super(wrapped);
        this.creditAmount = creditAmount;
    }

    @Override
    protected BigDecimal adjustment(BigDecimal runningTax) {
        return Money.scale(creditAmount.min(runningTax).negate());
    }

    @Override
    protected String label() {
        return "Tax credits";
    }
}
