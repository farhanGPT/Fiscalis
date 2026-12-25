package com.fiscalis.tax;

import com.fiscalis.domain.TaxLine;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pattern: Strategy (concrete strategy). Non-salaried (business / AOP) slab table. */
public class BusinessTaxStrategy implements TaxCalculator {

    private final TaxRateConfig config;

    public BusinessTaxStrategy(TaxRateConfig config) {
        this.config = config;
    }

    @Override
    public BigDecimal calculate(BigDecimal taxableIncome) {
        return config.calculateSlabTax(TaxRateConfig.NON_SALARIED, taxableIncome);
    }

    @Override
    public String describe() {
        return "Business slabs TY" + config.getTaxYear();
    }

    @Override
    public List<TaxLine> breakdown(BigDecimal taxableIncome) {
        List<TaxLine> lines = new ArrayList<>();
        lines.add(new TaxLine("Base tax (" + describe() + ")", calculate(taxableIncome)));
        return lines;
    }
}
