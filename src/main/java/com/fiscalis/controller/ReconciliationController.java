package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;

/**
 * UC6 Reconcile Wealth Variance. GRASP: Controller.
 * Variance = (assets now - before) - (liabilities now - before) - (inflows - expenses); balanced only at exactly 0.00.
 * Follows Deliverable 5, Sequence Diagram UC6 (updateFigure loops back into reconcile).
 */
public class ReconciliationController extends BaseController {

    public static final String PREV_ASSETS = "PREV_ASSETS";
    public static final String PREV_LIABILITIES = "PREV_LIABILITIES";
    public static final String LIABILITIES = "LIABILITIES";
    public static final String EXPENSES = "EXPENSES";

    private String returnId;

    public ReconciliationController(AppContext ctx) {
        super(ctx);
    }

    public Result<ReconciliationResult> reconcile(String id) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        this.returnId = id;
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(id);
            WealthStatement ws = ctx.getWealthDAO().findStatement(id);
            if (!ownsReturn(r) || ws == null) {
                return Result.fail("NO_DRAFT", "Open Form 116 first");
            }
            return reconcileAndSave(r, ws);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** field is one of PREV_ASSETS, PREV_LIABILITIES, LIABILITIES, EXPENSES. */
    public Result<ReconciliationResult> updateFigure(String field, BigDecimal newValue) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        if (returnId == null) {
            return Result.fail("NO_DRAFT", "Open Form 116 first");
        }
        if (newValue == null || newValue.signum() < 0) {
            return Result.fail("INVALID_VALUE", field + ": Enter an amount of zero or more");
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(returnId);
            WealthStatement ws = ctx.getWealthDAO().findStatement(returnId);
            if (!ownsReturn(r) || ws == null) {
                return Result.fail("NO_DRAFT", "Open Form 116 first");
            }
            if (!r.isEditable()) {
                return Result.fail("NOT_EDITABLE", "This return is " + r.getStateName() + " and locked for editing");
            }
            boolean opening = PREV_ASSETS.equals(field) || PREV_LIABILITIES.equals(field);
            if (opening && ctx.getWealthDAO().findPreviousClosing(effectiveTaxpayerId(), r.getTaxYear()) != null) {
                return Result.fail("INVALID_FIELDS", field + ": Opening balances are carried forward from last year");
            }
            if (PREV_ASSETS.equals(field)) {
                ws.setOpeningBalances(newValue, ws.getTotalLiabilitiesPrevious());
            } else if (PREV_LIABILITIES.equals(field)) {
                ws.setOpeningBalances(ws.getTotalAssetsPrevious(), newValue);
            } else if (LIABILITIES.equals(field)) {
                ws.setLiabilities(newValue);
            } else if (EXPENSES.equals(field)) {
                ws.setPersonalExpenses(newValue);
            } else {
                return Result.fail("INVALID_FIELDS", "Unknown field " + field);
            }
            return reconcileAndSave(r, ws);
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not save the change. Please retry.");
        }
    }

    private Result<ReconciliationResult> reconcileAndSave(TaxReturn r, WealthStatement ws) {
        BigDecimal inflows = ctx.getTaxReturnDAO().getDeclaredInflows(r.getReturnId());
        if (inflows == null) {
            return Result.fail("INFLOWS_UNAVAILABLE", "Inflows unavailable: enter income in Form 114 first");
        }
        ws.recalculateTotals();
        ReconciliationResult result = ctx.getWealthReconciler().reconcile(ws, inflows);
        if (r.isEditable()) {
            ws.markReconciled(result.getVariance(), result.isBalanced());
            ctx.getWealthDAO().save(ws);
            logAction("RECONCILE");
        }
        return Result.ok(result);
    }
}
