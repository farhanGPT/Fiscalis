package com.fiscalis.domain;

import java.math.BigDecimal;
import java.util.List;

/** Read-only snapshot of a return's figures for the SummaryBar, review step and submit screen. */
public record ReturnSummary(BigDecimal grossIncome,
                            BigDecimal deductions,
                            BigDecimal taxableIncome,
                            String strategyName,
                            List<TaxLine> lines,
                            BigDecimal calculatedTaxLiability,
                            BigDecimal withholdingTaxPaid,
                            BigDecimal taxCredits,
                            BigDecimal netPayable,
                            boolean refundable,
                            int daysLate) { }
