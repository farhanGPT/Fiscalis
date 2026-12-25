package com.fiscalis.controller.view;

import com.fiscalis.domain.Asset;
import com.fiscalis.domain.AssetCategory;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Asset ledger grouped by category, its total, and the latest reconciliation for the widget. */
public record LedgerView(String returnId,
                         Map<AssetCategory, List<Asset>> assetsByCategory,
                         BigDecimal total,
                         boolean editable,
                         ReconciliationResult reconciliation) { }
