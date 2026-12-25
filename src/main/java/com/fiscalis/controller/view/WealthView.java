package com.fiscalis.controller.view;

import com.fiscalis.domain.WealthFigures;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;

/** Form 116 screen data. reconciliation is null when declared inflows are unavailable. */
public record WealthView(String returnId,
                         int taxYear,
                         WealthStatement statement,
                         WealthFigures previousFigures,
                         BigDecimal ledgerTotal,
                         BigDecimal declaredInflows,
                         ReconciliationResult reconciliation,
                         boolean editable,
                         boolean firstTimeFiler) { }
