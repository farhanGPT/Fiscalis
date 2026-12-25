package com.fiscalis.wealth;

import com.fiscalis.domain.WealthStatement;
import com.fiscalis.util.Money;

import java.math.BigDecimal;

/**
 * Checks that the increase in net worth is explained by declared inflows minus expenses.
 * GRASP: Pure Fabrication, High Cohesion. Balanced only when the variance is exactly 0.00.
 */
public class WealthReconciler {

    public static final String SUGGEST_NEGATIVE = "Check for under-declared personal expenses.";
    public static final String SUGGEST_POSITIVE =
            "Check for undeclared inflows, unrecorded liabilities, or assets entered above historical cost.";
    public static final String WARN_NO_OPENING = "Opening balances not entered";

    public ReconciliationResult reconcile(WealthStatement ws, BigDecimal declaredInflows) {
        BigDecimal variance = ws.calculateVariance(declaredInflows);
        BigDecimal assetChange = ws.getAssetChange();
        BigDecimal liabilityChange = ws.getLiabilityChange();

        String breakdown = "Change in assets:       " + Money.formatPkr(assetChange) + "\n"
                + "Change in liabilities:  " + Money.formatPkr(liabilityChange) + "\n"
                + "Declared inflows:       " + Money.formatPkr(declaredInflows) + "\n"
                + "Personal expenses:      " + Money.formatPkr(ws.getPersonalExpenses()) + "\n"
                + "Gap:                    " + Money.formatSignedPkr(variance);

        ReconciliationResult result = new ReconciliationResult(variance, breakdown, assetChange,
                liabilityChange, declaredInflows, ws.getPersonalExpenses());

        if (variance.compareTo(BigDecimal.ZERO) == 0) {
            result.markBalanced();
        } else if (variance.signum() < 0) {
            result.addSuggestion(SUGGEST_NEGATIVE);
        } else {
            result.addSuggestion(SUGGEST_POSITIVE);
        }

        boolean noOpening = Money.isZero(ws.getTotalAssetsPrevious()) && Money.isZero(ws.getTotalLiabilitiesPrevious());
        if (!ws.isOpeningBalancesEntered() && noOpening) {
            result.warning(WARN_NO_OPENING);
        }
        return result;
    }
}
