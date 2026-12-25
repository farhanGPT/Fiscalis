package com.fiscalis.domain;

import java.math.BigDecimal;

/** One income line of Form 114 (code from IncomeCodes). */
public class IncomeEntry {

    private final String incomeType;
    private final String description;
    private final BigDecimal amount;

    public IncomeEntry(String incomeType, String description, BigDecimal amount) {
        this.incomeType = incomeType;
        this.description = description;
        this.amount = amount;
    }

    public boolean isDeduction() {
        return IncomeCodes.isDeduction(incomeType);
    }

    public String getIncomeType() { return incomeType; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
}
