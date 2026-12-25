package com.fiscalis.tax;

import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;

import java.math.BigDecimal;

/**
 * Builds the calculator for a taxpayer: picks the strategy for the category and wraps it in decorators.
 * Pattern: Factory. GRASP: Pure Fabrication, High Cohesion.
 * This is the ONLY place that chooses behaviour by taxpayer category.
 * Chain (inner -> outer): strategy -> high-income surcharge -> non-filer surcharge -> late penalty -> credits.
 */
public class TaxStrategyFactory {

    /** Signature from Diagram 1C. "Late" is measured against today. */
    public TaxCalculator createCalculator(TaxpayerCategory c, TaxRateConfig cfg, boolean isFiler, boolean isLate) {
        int daysLate = 0;
        if (isLate) {
            daysLate = Math.max(0, Dates.daysBetween(cfg.getFilingDeadline(), Dates.today()));
        }
        return createCalculator(c, cfg, isFiler, daysLate, Money.ZERO);
    }

    public TaxCalculator createCalculator(TaxpayerCategory c, TaxRateConfig cfg, boolean isFiler,
                                          int daysLate, BigDecimal taxCredits) {
        TaxCalculator calculator = createStrategy(c, cfg);

        BigDecimal highIncomeRate = highIncomeSurchargeRate(c, cfg);
        if (highIncomeRate != null) {
            calculator = new SurchargeDecorator(calculator,
                    "Surcharge (income above " + Money.format(cfg.getSurchargeThreshold()) + ")",
                    highIncomeRate, cfg.getSurchargeThreshold());
        }
        if (!isFiler) {
            calculator = new SurchargeDecorator(calculator,
                    "Non-filer surcharge (" + cfg.getNonFilerSurchargeRate().stripTrailingZeros().toPlainString() + "%)",
                    cfg.getNonFilerSurchargeRate(), BigDecimal.ZERO);
        }
        if (daysLate > 0) {
            calculator = new LateFilingPenaltyDecorator(calculator, daysLate, cfg.getLatePenaltyPerDay(),
                    cfg.getLatePenaltyCapPercent(), cfg.getLatePenaltyMinimum());
        }
        if (taxCredits != null && taxCredits.signum() > 0) {
            calculator = new TaxCreditDecorator(calculator, taxCredits);
        }
        return calculator;
    }

    private TaxCalculator createStrategy(TaxpayerCategory c, TaxRateConfig cfg) {
        switch (c) {
            case SALARIED:
                return new SalariedTaxStrategy(cfg);
            case BUSINESS:
                return new BusinessTaxStrategy(cfg);
            case IT_FREELANCE_EXPORT:
                return new ExportIncomeTaxStrategy(cfg);
            default:
                throw new IllegalArgumentException("Unknown category " + c);
        }
    }

    /** Rate of the high-income surcharge, or null when the category has none (export). */
    private BigDecimal highIncomeSurchargeRate(TaxpayerCategory c, TaxRateConfig cfg) {
        switch (c) {
            case SALARIED:
                return cfg.getSurchargeRateSalaried();
            case BUSINESS:
                return cfg.getSurchargeRateNonSalaried();
            default:
                return null;
        }
    }
}
