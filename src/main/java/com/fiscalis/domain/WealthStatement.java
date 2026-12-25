package com.fiscalis.domain;

import com.fiscalis.util.Money;

import java.math.BigDecimal;

/**
 * Form 116 wealth statement for one return.
 * GRASP: Information Expert (computes its own variance).
 * Variance = (assets now - assets before) - (liabilities now - liabilities before) - (inflows - expenses).
 */
public class WealthStatement {

    private final String wealthId;
    private final String returnId;
    private BigDecimal totalAssetsCurrent = Money.ZERO;
    private BigDecimal totalAssetsPrevious = Money.ZERO;
    private BigDecimal totalLiabilitiesCurrent = Money.ZERO;
    private BigDecimal totalLiabilitiesPrevious = Money.ZERO;
    private BigDecimal personalExpenses = Money.ZERO;
    private BigDecimal reconciledVariance = Money.ZERO;
    private boolean balanced;
    private boolean openingBalancesEntered;
    private final AssetLedger ledger = new AssetLedger();

    public WealthStatement(String wealthId, String returnId) {
        this.wealthId = wealthId;
        this.returnId = returnId;
    }

    public AssetLedger getLedger() {
        return ledger;
    }

    public void setOpeningBalances(BigDecimal prevAssets, BigDecimal prevLiabilities) {
        this.totalAssetsPrevious = Money.scale(Money.orZero(prevAssets));
        this.totalLiabilitiesPrevious = Money.scale(Money.orZero(prevLiabilities));
        this.openingBalancesEntered = true;
    }

    public void setLiabilities(BigDecimal amount) {
        this.totalLiabilitiesCurrent = Money.scale(Money.orZero(amount));
    }

    public void setPersonalExpenses(BigDecimal amount) {
        this.personalExpenses = Money.scale(Money.orZero(amount));
    }

    /** Current assets always come from the ledger. */
    public void recalculateTotals() {
        this.totalAssetsCurrent = ledger.getTotal();
    }

    public BigDecimal getAssetChange() {
        return totalAssetsCurrent.subtract(totalAssetsPrevious);
    }

    public BigDecimal getLiabilityChange() {
        return totalLiabilitiesCurrent.subtract(totalLiabilitiesPrevious);
    }

    public BigDecimal calculateVariance(BigDecimal declaredInflows) {
        BigDecimal netInflow = declaredInflows.subtract(personalExpenses);
        return Money.scale(getAssetChange().subtract(getLiabilityChange()).subtract(netInflow));
    }

    public void markReconciled(BigDecimal variance, boolean isBalanced) {
        this.reconciledVariance = Money.scale(variance);
        this.balanced = isBalanced;
    }

    public boolean isBalanced() {
        return balanced;
    }

    /** Used only by the DAO when rebuilding from a row. */
    public void restore(BigDecimal assetsCurrent, BigDecimal assetsPrevious, BigDecimal liabilitiesCurrent,
                        BigDecimal liabilitiesPrevious, BigDecimal expenses, BigDecimal variance,
                        boolean isBalanced, boolean openingEntered) {
        this.totalAssetsCurrent = assetsCurrent;
        this.totalAssetsPrevious = assetsPrevious;
        this.totalLiabilitiesCurrent = liabilitiesCurrent;
        this.totalLiabilitiesPrevious = liabilitiesPrevious;
        this.personalExpenses = expenses;
        this.reconciledVariance = variance;
        this.balanced = isBalanced;
        this.openingBalancesEntered = openingEntered;
    }

    public String getWealthId() { return wealthId; }
    public String getReturnId() { return returnId; }
    public BigDecimal getTotalAssetsCurrent() { return totalAssetsCurrent; }
    public BigDecimal getTotalAssetsPrevious() { return totalAssetsPrevious; }
    public BigDecimal getTotalLiabilitiesCurrent() { return totalLiabilitiesCurrent; }
    public BigDecimal getTotalLiabilitiesPrevious() { return totalLiabilitiesPrevious; }
    public BigDecimal getPersonalExpenses() { return personalExpenses; }
    public BigDecimal getReconciledVariance() { return reconciledVariance; }
    public boolean isOpeningBalancesEntered() { return openingBalancesEntered; }
}
