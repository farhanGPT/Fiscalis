package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.WealthInput;
import com.fiscalis.controller.view.WealthView;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.WealthFigures;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;

/**
 * UC5 Prepare Wealth Statement (Form 116). GRASP: Controller.
 * enterWealthDetails takes one WealthInput object instead of three BigDecimals (it carries both
 * opening values). Follows Deliverable 5, Sequence Diagram UC5.
 */
public class WealthStatementController extends BaseController {

    private String returnId;
    private int taxYear;
    private WealthInput pendingInput;

    public WealthStatementController(AppContext ctx) {
        super(ctx);
    }

    public Result<WealthView> openWealthStatement(int year) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findDraft(effectiveTaxpayerId(), year);
            if (r == null || r.getIncomeEntries().isEmpty()) {
                return Result.fail("NO_DRAFT_114", "Start Form 114 first");
            }
            WealthFigures previous = ctx.getWealthDAO().findPreviousClosing(effectiveTaxpayerId(), year);
            WealthStatement ws = ctx.getWealthDAO().findStatement(r.getReturnId());
            if (ws == null) {
                ws = r.getOrCreateWealthStatement(previous);      // Creator
                if (r.isEditable()) {
                    ctx.getWealthDAO().save(ws);                   // so the Asset Ledger tab can use it
                }
            }
            this.returnId = r.getReturnId();
            this.taxYear = year;
            this.pendingInput = null;
            return Result.ok(view(r, ws, previous));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Applies the typed figures in memory and returns the new reconciliation (saved by saveDraft). */
    public Result<WealthView> enterWealthDetails(WealthInput input) {
        String invalid = validate(input);
        if (invalid != null) {
            return Result.fail("INVALID_VALUE", invalid);
        }
        try {
            Loaded loaded = load();
            if (loaded.failure != null) {
                return loaded.failure;
            }
            apply(loaded, input);
            pendingInput = input;
            return Result.ok(view(loaded.taxReturn, loaded.statement, loaded.previous));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Saves even when unbalanced: the draft stays unbalanced and Submit stays blocked. */
    public Result<WealthView> saveDraft() {
        try {
            Loaded loaded = load();
            if (loaded.failure != null) {
                return loaded.failure;
            }
            if (pendingInput != null) {
                apply(loaded, pendingInput);
            }
            loaded.statement.recalculateTotals();
            BigDecimal inflows = ctx.getTaxReturnDAO().getDeclaredInflows(returnId);
            if (inflows != null) {
                ReconciliationResult result = ctx.getWealthReconciler().reconcile(loaded.statement, inflows);
                loaded.statement.markReconciled(result.getVariance(), result.isBalanced());
            }
            ctx.getWealthDAO().save(loaded.statement);
            pendingInput = null;
            logAction("SAVE_FORM_116");
            return Result.ok(view(loaded.taxReturn, loaded.statement, loaded.previous));
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not save the wealth statement. Please retry.");
        }
    }

    private String validate(WealthInput input) {
        if (input == null || input.currentLiabilities() == null || input.personalExpenses() == null) {
            return "Enter current liabilities and personal expenses";
        }
        if (input.currentLiabilities().signum() < 0 || input.personalExpenses().signum() < 0) {
            return "Amounts cannot be negative";
        }
        if (isNegative(input.prevAssets()) || isNegative(input.prevLiabilities())) {
            return "Opening balances cannot be negative";
        }
        return null;
    }

    private boolean isNegative(BigDecimal value) {
        return value != null && value.signum() < 0;
    }

    /** Opening balances are typed only by first-time filers; everyone else has them carried forward. */
    private void apply(Loaded loaded, WealthInput input) {
        if (loaded.previous == null && input.prevAssets() != null && input.prevLiabilities() != null) {
            loaded.statement.setOpeningBalances(input.prevAssets(), input.prevLiabilities());
        }
        loaded.statement.setLiabilities(input.currentLiabilities());
        loaded.statement.setPersonalExpenses(input.personalExpenses());
    }

    private static class Loaded {
        TaxReturn taxReturn;
        WealthStatement statement;
        WealthFigures previous;
        Result<WealthView> failure;
    }

    private Loaded load() {
        Loaded loaded = new Loaded();
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            loaded.failure = access.asFailure();
            return loaded;
        }
        if (returnId == null) {
            loaded.failure = Result.fail("NO_DRAFT_114", "Start Form 114 first");
            return loaded;
        }
        loaded.taxReturn = ctx.getTaxReturnDAO().findById(returnId);
        loaded.statement = ctx.getWealthDAO().findStatement(returnId);
        loaded.previous = ctx.getWealthDAO().findPreviousClosing(effectiveTaxpayerId(), taxYear);
        if (!ownsReturn(loaded.taxReturn) || loaded.statement == null) {
            loaded.failure = Result.fail("NO_DRAFT_114", "Start Form 114 first");
        } else if (!loaded.taxReturn.isEditable()) {
            loaded.failure = Result.fail("NOT_EDITABLE",
                    "This return is " + loaded.taxReturn.getStateName() + " and locked for editing");
        }
        return loaded;
    }

    private WealthView view(TaxReturn r, WealthStatement ws, WealthFigures previous) {
        ws.recalculateTotals();
        BigDecimal inflows = ctx.getTaxReturnDAO().getDeclaredInflows(r.getReturnId());
        ReconciliationResult result = null;
        if (inflows != null) {
            result = ctx.getWealthReconciler().reconcile(ws, inflows);
        }
        return new WealthView(r.getReturnId(), r.getTaxYear(), ws, previous, ws.getLedger().getTotal(), inflows,
                result, r.isEditable(), previous == null);
    }
}
