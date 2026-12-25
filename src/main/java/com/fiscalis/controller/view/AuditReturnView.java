package com.fiscalis.controller.view;

import com.fiscalis.domain.AuditLog;
import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.wealth.ReconciliationResult;

import java.util.List;

/** Everything an officer reviews for one return (all read-only). statement may be null. */
public record AuditReturnView(TaxReturn taxReturn,
                              ReturnSummary summary,
                              WealthStatement statement,
                              ReconciliationResult reconciliation,
                              List<AuditLog> auditLogEntries) { }
