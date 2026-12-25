package com.fiscalis.controller.view;

import com.fiscalis.domain.AtlStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Taxpayer dashboard (S2). stateName is null when no return exists for the year.
 * wealthStatus is "BALANCED", "GAP" or "NOT_STARTED".
 */
public record DashboardView(String firstName,
                            int taxYear,
                            boolean hasNtn,
                            String ntn,
                            AtlStatus atlStatus,
                            String stateName,
                            BigDecimal netPayable,
                            String wealthStatus,
                            BigDecimal variance,
                            LocalDate filingDeadline,
                            int daysToDeadline,
                            Map<String, BigDecimal> incomeBySource,
                            boolean form114Saved,
                            boolean form116Saved,
                            boolean submitted,
                            boolean paid) { }
