package com.fiscalis.tax;

import com.fiscalis.domain.TaxLine;
import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pattern: Strategy (concrete strategy). IT / freelance export: a flat percentage of export income. */
public class ExportIncomeTaxStrategy implements TaxCalculator {

    private final TaxRateConfig config;

    public ExportIncomeTaxStrategy(TaxRateConfig config) {
        this.config = config;
    }

    @Override
    public BigDecimal calculate(BigDecimal taxableIncome) {
        if (taxableIncome == null || taxableIncome.signum() <= 0) {
            return Money.ZERO;
        }
        return Money.percentOf(taxableIncome, config.getExportRate());
    }

    @Override
    public String describe() {
        return "Export " + config.getExportRate().stripTrailingZeros().toPlainString() + "% TY" + config.getTaxYear();
    }

    @Override
    public List<TaxLine> breakdown(BigDecimal taxableIncome) {
        List<TaxLine> lines = new ArrayList<>();
        lines.add(new TaxLine("Base tax (" + describe() + ")", calculate(taxableIncome)));
        return lines;
    }
}
