package com.fiscalis.domain;

import java.math.BigDecimal;

/** Tax already withheld at source (code from WithholdingCodes). */
public class WithholdingEntry {

    private final String type;
    private final BigDecimal amount;

    public WithholdingEntry(String type, BigDecimal amount) {
        this.type = type;
        this.amount = amount;
    }

    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
}
