package com.fiscalis.wealth;

import java.math.BigDecimal;

/** Outcome of one reconciliation run, shown by the ReconcilerWidget. */
public class ReconciliationResult {

    private final BigDecimal variance;
    private final String breakdown;
    private final BigDecimal assetChange;
    private final BigDecimal liabilityChange;
    private final BigDecimal inflows;
    private final BigDecimal expenses;
    private boolean balanced;
    private String suggestion;
    private String warning;

    public ReconciliationResult(BigDecimal variance, String breakdown, BigDecimal assetChange,
                                BigDecimal liabilityChange, BigDecimal inflows, BigDecimal expenses) {
        this.variance = variance;
        this.breakdown = breakdown;
        this.assetChange = assetChange;
        this.liabilityChange = liabilityChange;
        this.inflows = inflows;
        this.expenses = expenses;
    }

    public void markBalanced() {
        this.balanced = true;
    }

    public void addSuggestion(String text) {
        this.suggestion = text;
    }

    public void warning(String text) {
        this.warning = text;
    }

    public BigDecimal getVariance() { return variance; }
    public boolean isBalanced() { return balanced; }
    public String getBreakdown() { return breakdown; }
    public String getSuggestion() { return suggestion; }
    public String getWarning() { return warning; }
    public BigDecimal getAssetChange() { return assetChange; }
    public BigDecimal getLiabilityChange() { return liabilityChange; }
    public BigDecimal getInflows() { return inflows; }
    public BigDecimal getExpenses() { return expenses; }
}
