package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.LedgerView;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.AssetCategory;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * UC4 Manage Asset Ledger (historical cost). GRASP: Controller.
 * Every change loads the statement fresh, changes it, re-reconciles and saves, so the
 * Form 116 screen's other controllers never overwrite each other with stale copies.
 * Follows Deliverable 5, Sequence Diagram UC4.
 */
public class AssetLedgerController extends BaseController {

    private String returnId;
    private AssetCategory selectedCategory;
    // Asset waiting for "Add anyway?" after a POSSIBLE_DUPLICATE warning.
    private AssetCategory pendingCategory;
    private String pendingDescription;
    private BigDecimal pendingValue;
    private LocalDate pendingDate;

    public AssetLedgerController(AppContext ctx) {
        super(ctx);
    }

    public Result<LedgerView> openAssetLedger(String id) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(id);
            if (!ownsReturn(r)) {
                return Result.fail("NOT_FOUND", "Return not found");
            }
            WealthStatement ws = ctx.getWealthDAO().findStatement(id);
            if (ws == null) {
                return Result.fail("NO_DRAFT", "Open Form 116 first");
            }
            this.returnId = id;
            return Result.ok(view(r, ws, reconcileOnly(ws)));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** UI state only (which category the Add dialog starts with). */
    public void selectCategory(AssetCategory c) {
        this.selectedCategory = c;
    }

    public AssetCategory getSelectedCategory() {
        return selectedCategory;
    }

    public Result<LedgerView> addAsset(AssetCategory category, String description, BigDecimal value, LocalDate acquired) {
        if (category == null || description == null || description.isBlank()) {
            return Result.fail("INVALID_FIELDS", "description: Enter a category and a description");
        }
        if (value == null || value.signum() <= 0) {
            return Result.fail("INVALID_VALUE", "value: Value must be greater than zero");
        }
        if (acquired == null || acquired.isAfter(Dates.today())) {
            return Result.fail("FUTURE_DATE", "date: Acquisition date cannot be in the future");
        }
        try {
            Loaded loaded = load();
            if (loaded.failure != null) {
                return loaded.failure;
            }
            if (loaded.statement.getLedger().isDuplicate(description, acquired, value)) {
                pendingCategory = category;
                pendingDescription = description;
                pendingValue = value;
                pendingDate = acquired;
                return Result.fail("POSSIBLE_DUPLICATE", "Possible duplicate. Add anyway?");
            }
            loaded.statement.getLedger().addAsset(category, description, value, acquired);   // Creator
            return saveAndView(loaded, "ADD_ASSET");
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not save the asset. Please retry.");
        }
    }

    /** The user said "Add anyway" to the duplicate warning. */
    public Result<LedgerView> confirmDuplicate() {
        if (pendingDescription == null) {
            return Result.fail("NOT_FOUND", "There is no asset waiting to be added");
        }
        try {
            Loaded loaded = load();
            if (loaded.failure != null) {
                return loaded.failure;
            }
            loaded.statement.getLedger().addAsset(pendingCategory, pendingDescription, pendingValue, pendingDate);
            cancelDuplicate();
            return saveAndView(loaded, "ADD_ASSET");
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not save the asset. Please retry.");
        }
    }

    public void cancelDuplicate() {
        pendingCategory = null;
        pendingDescription = null;
        pendingValue = null;
        pendingDate = null;
    }

    public Result<LedgerView> editAsset(String assetId, BigDecimal value, LocalDate acquired) {
        if (value == null || value.signum() <= 0) {
            return Result.fail("INVALID_VALUE", "value: Value must be greater than zero");
        }
        if (acquired == null || acquired.isAfter(Dates.today())) {
            return Result.fail("FUTURE_DATE", "date: Acquisition date cannot be in the future");
        }
        try {
            Loaded loaded = load();
            if (loaded.failure != null) {
                return loaded.failure;
            }
            if (loaded.statement.getLedger().find(assetId) == null) {
                return Result.fail("NOT_FOUND", "Asset not found");
            }
            loaded.statement.getLedger().editAsset(assetId, value, acquired);
            return saveAndView(loaded, "EDIT_ASSET");
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not save the asset. Please retry.");
        }
    }

    public Result<LedgerView> deleteAsset(String assetId) {
        try {
            Loaded loaded = load();
            if (loaded.failure != null) {
                return loaded.failure;
            }
            loaded.statement.getLedger().removeAsset(assetId);
            return saveAndView(loaded, "DELETE_ASSET");
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not delete the asset. Please retry.");
        }
    }

    /** Return + statement freshly read from the database, or the failure to report. */
    private static class Loaded {
        TaxReturn taxReturn;
        WealthStatement statement;
        Result<LedgerView> failure;
    }

    private Loaded load() {
        Loaded loaded = new Loaded();
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            loaded.failure = access.asFailure();
            return loaded;
        }
        if (returnId == null) {
            loaded.failure = Result.fail("NO_DRAFT", "Open Form 116 first");
            return loaded;
        }
        loaded.taxReturn = ctx.getTaxReturnDAO().findById(returnId);
        loaded.statement = ctx.getWealthDAO().findStatement(returnId);
        if (!ownsReturn(loaded.taxReturn) || loaded.statement == null) {
            loaded.failure = Result.fail("NO_DRAFT", "Open Form 116 first");
        } else if (!loaded.taxReturn.isEditable()) {
            loaded.failure = Result.fail("NOT_EDITABLE",
                    "This return is " + loaded.taxReturn.getStateName() + " and locked for editing");
        }
        return loaded;
    }

    /** recalculateTotals -> save -> inflows -> reconcile -> markReconciled + save (as in the SD). */
    private Result<LedgerView> saveAndView(Loaded loaded, String action) {
        WealthStatement ws = loaded.statement;
        ws.recalculateTotals();
        ReconciliationResult result = null;
        BigDecimal inflows = ctx.getTaxReturnDAO().getDeclaredInflows(returnId);
        if (inflows != null) {
            result = ctx.getWealthReconciler().reconcile(ws, inflows);
            ws.markReconciled(result.getVariance(), result.isBalanced());
        }
        ctx.getWealthDAO().save(ws);
        logAction(action);
        return Result.ok(view(loaded.taxReturn, ws, result));
    }

    /** Reconciles for display only (nothing saved). Null when inflows are unavailable. */
    private ReconciliationResult reconcileOnly(WealthStatement ws) {
        BigDecimal inflows = ctx.getTaxReturnDAO().getDeclaredInflows(ws.getReturnId());
        if (inflows == null) {
            return null;
        }
        return ctx.getWealthReconciler().reconcile(ws, inflows);
    }

    private LedgerView view(TaxReturn r, WealthStatement ws, ReconciliationResult result) {
        return new LedgerView(ws.getReturnId(), ws.getLedger().groupByCategory(), ws.getLedger().getTotal(),
                r.isEditable(), result);
    }
}
