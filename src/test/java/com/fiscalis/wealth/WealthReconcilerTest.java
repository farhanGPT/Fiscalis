package com.fiscalis.wealth;

import com.fiscalis.domain.AssetCategory;
import com.fiscalis.domain.AssetLedger;
import com.fiscalis.domain.WealthStatement;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static com.fiscalis.TestConfigs.pkr;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WealthReconcilerTest {

    private final WealthReconciler reconciler = new WealthReconciler();

    private WealthStatement ali2027() {
        WealthStatement ws = new WealthStatement("w", "r");
        ws.setOpeningBalances(pkr("6500000"), pkr("800000"));
        ws.setLiabilities(pkr("900000"));
        ws.setPersonalExpenses(pkr("1300000"));
        AssetLedger l = ws.getLedger();
        l.addAsset(AssetCategory.PROPERTY, "House, Bahria Town", pkr("4000000"), LocalDate.of(2019, 3, 10));
        l.addAsset(AssetCategory.PROPERTY, "Plot, DHA Phase 2", pkr("500000"), LocalDate.of(2026, 8, 12));
        l.addAsset(AssetCategory.VEHICLE, "Honda Civic 2020", pkr("1500000"), LocalDate.of(2020, 8, 20));
        l.addAsset(AssetCategory.VEHICLE, "Honda CD70 motorcycle", pkr("300000"), LocalDate.of(2026, 9, 3));
        l.addAsset(AssetCategory.BANK_ACCOUNT, "HBL savings", pkr("1500000"), LocalDate.of(2023, 1, 5));
        l.addAsset(AssetCategory.CASH, "Cash at home", pkr("200000"), LocalDate.of(2026, 10, 1));
        ws.recalculateTotals();
        return ws;
    }

    private WealthStatement sara2026() {
        WealthStatement ws = new WealthStatement("w", "r");
        ws.setOpeningBalances(pkr("8000000"), pkr("1000000"));
        ws.setLiabilities(pkr("1500000"));
        ws.setPersonalExpenses(pkr("1000000"));
        AssetLedger l = ws.getLedger();
        l.addAsset(AssetCategory.PROPERTY, "Shop, Saddar", pkr("7000000"), LocalDate.of(2018, 5, 20));
        l.addAsset(AssetCategory.VEHICLE, "Toyota Corolla", pkr("2500000"), LocalDate.of(2021, 9, 9));
        l.addAsset(AssetCategory.BANK_ACCOUNT, "UBL business", pkr("1200000"), LocalDate.of(2023, 11, 30));
        l.addAsset(AssetCategory.CASH, "Cash in shop", pkr("300000"), LocalDate.of(2026, 6, 30));
        ws.recalculateTotals();
        return ws;
    }

    @Test
    void aliIsBalanced() {
        WealthStatement ws = ali2027();
        assertEquals(0, pkr("8000000").compareTo(ws.getTotalAssetsCurrent()));
        ReconciliationResult r = reconciler.reconcile(ws, pkr("2700000"));
        assertEquals(0, pkr("0").compareTo(r.getVariance()));
        assertTrue(r.isBalanced());
        assertNull(r.getSuggestion());
    }

    @Test
    void saraHasPositiveGap() {
        ReconciliationResult r = reconciler.reconcile(sara2026(), pkr("3000000"));
        assertEquals(0, pkr("500000").compareTo(r.getVariance()));
        assertFalse(r.isBalanced());
        assertEquals(WealthReconciler.SUGGEST_POSITIVE, r.getSuggestion());
    }

    @Test
    void saraFixesByLowerExpenses() {
        WealthStatement ws = sara2026();
        ws.setPersonalExpenses(pkr("500000"));
        assertTrue(reconciler.reconcile(ws, pkr("3000000")).isBalanced());
    }

    @Test
    void saraFixesByHigherLiabilities() {
        WealthStatement ws = sara2026();
        ws.setLiabilities(pkr("2000000"));
        assertTrue(reconciler.reconcile(ws, pkr("3000000")).isBalanced());
    }

    @Test
    void raisingExpensesMovesGapUp() {
        WealthStatement ws = sara2026();
        ws.setPersonalExpenses(pkr("2000000"));
        assertEquals(0, pkr("1500000").compareTo(reconciler.reconcile(ws, pkr("3000000")).getVariance()));
    }

    @Test
    void negativeGapSuggestsExpenses() {
        WealthStatement ws = ali2027();
        ReconciliationResult r = reconciler.reconcile(ws, pkr("2800000"));
        assertEquals(0, pkr("-100000").compareTo(r.getVariance()));
        assertEquals(WealthReconciler.SUGGEST_NEGATIVE, r.getSuggestion());
    }

    @Test
    void addingAssetChangesVariance() {
        WealthStatement ws = ali2027();
        ws.getLedger().addAsset(AssetCategory.CASH, "Extra cash", pkr("50000"), LocalDate.now());
        ws.recalculateTotals();
        assertEquals(0, pkr("50000").compareTo(reconciler.reconcile(ws, pkr("2700000")).getVariance()));
    }

    @Test
    void warnsWhenNoOpeningBalances() {
        WealthStatement ws = new WealthStatement("w", "r");
        assertNotNull(reconciler.reconcile(ws, pkr("0")).getWarning());
    }

    @Test
    void assetValidation() {
        AssetLedger l = new AssetLedger();
        assertThrows(IllegalArgumentException.class,
                () -> l.addAsset(AssetCategory.CASH, "Zero", pkr("0"), LocalDate.now()));
        assertThrows(IllegalArgumentException.class,
                () -> l.addAsset(AssetCategory.CASH, "Neg", pkr("-1"), LocalDate.now()));
        assertThrows(IllegalArgumentException.class,
                () -> l.addAsset(AssetCategory.CASH, "Future", pkr("10"), LocalDate.now().plusDays(1)));
    }

    @Test
    void duplicateDetection() {
        AssetLedger l = new AssetLedger();
        l.addAsset(AssetCategory.CASH, "Cash at home", pkr("100"), LocalDate.of(2026, 1, 1));
        assertTrue(l.isDuplicate("cash at home ", LocalDate.of(2026, 1, 1), pkr("100")));
        assertFalse(l.isDuplicate("Cash at home", LocalDate.of(2026, 1, 2), pkr("100")));
        assertEquals(4, l.groupByCategory().size());
    }
}
