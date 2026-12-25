package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.AuditReturnView;
import com.fiscalis.controller.view.ReturnRow;
import com.fiscalis.controller.view.TaxpayerReturns;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.AuditLog;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.UserRole;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.state.InvalidStateTransitionException;
import com.fiscalis.state.ReturnState;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;

import java.util.ArrayList;
import java.util.List;

/**
 * UC11 Flag Return for Audit (FBR officer only). GRASP: Controller.
 * Officers can only read taxpayer figures: no method here changes tax data.
 * Follows Deliverable 5, Sequence Diagram UC11.
 */
public class FlagAuditController extends BaseController {

    public FlagAuditController(AppContext ctx) {
        super(ctx);
    }

    public Result<TaxpayerReturns> searchTaxpayer(String ntnOrCnic) {
        Result<Void> access = requireRole(UserRole.FBR_OFFICER);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            Taxpayer t = ctx.getUserDAO().findTaxpayerByCnicOrNtn(ntnOrCnic);
            if (t == null) {
                return Result.fail("NOT_FOUND", "No taxpayer found with that NTN or CNIC");
            }
            List<TaxReturn> submitted = ctx.getTaxReturnDAO().findSubmittedReturns(t.getUserId());
            if (submitted.isEmpty()) {
                return Result.fail("NOTHING_TO_AUDIT", t.getFullName() + " has no submitted returns");
            }
            List<ReturnRow> rows = new ArrayList<>();
            for (TaxReturn r : submitted) {
                rows.add(new ReturnRow(r.getReturnId(), r.getTaxYear(), r.getStateName(), r.getNetPayable(), warningsFor(r)));
            }
            return Result.ok(new TaxpayerReturns(t.getUserId(), t.getFullName(), t.getNtn(),
                    ClientPortfolioController.maskCnic(t.getCnic()), t.getAtlStatus(), rows));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Short warning chips shown next to each return. */
    private List<String> warningsFor(TaxReturn r) {
        List<String> warnings = new ArrayList<>();
        WealthStatement ws = ctx.getWealthDAO().findStatement(r.getReturnId());
        if (ws == null) {
            warnings.add("No wealth statement");
        } else if (ws.getReconciledVariance().compareTo(java.math.BigDecimal.ZERO) != 0) {
            warnings.add("Wealth gap " + Money.formatSignedPkr(ws.getReconciledVariance()));
        }
        TaxRateConfig cfg = ctx.getTaxConfigDAO().getConfig(r.getTaxYear());
        if (cfg != null && r.getSubmissionDate() != null
                && r.getSubmissionDate().toLocalDate().isAfter(cfg.getFilingDeadline())) {
            warnings.add("Late filing");
        }
        return warnings;
    }

    public Result<AuditReturnView> selectReturn(String returnId) {
        Result<Void> access = requireRole(UserRole.FBR_OFFICER);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(returnId);
            if (r == null || r.isEditable()) {
                return Result.fail("NOT_FOUND", "Submitted return not found");
            }
            Taxpayer owner = ctx.getUserDAO().findTaxpayerById(r.getTaxpayerId());
            recalculate(r, owner);      // only to build the breakdown lines for display
            WealthStatement ws = ctx.getWealthDAO().findStatement(returnId);
            ReconciliationResult rec = null;
            if (ws != null) {
                rec = ctx.getWealthReconciler().reconcile(ws, r.getDeclaredInflows());
            }
            List<AuditLog> logs = ctx.getAuditDAO().findLogForReturn(returnId);
            return Result.ok(new AuditReturnView(r, r.getSummary(), ws, rec, logs));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<AuditLog> flagForAudit(String returnId, String reason, String lineItem) {
        Result<Void> access = requireRole(UserRole.FBR_OFFICER);
        if (!access.isOk()) {
            return access.asFailure();
        }
        if (reason == null || reason.isBlank()) {
            return Result.fail("REASON_REQUIRED", "reason: Enter the reason for the audit");
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(returnId);
            if (r == null) {
                return Result.fail("NOT_FOUND", "Return not found");
            }
            ReturnState before = r.getState();
            AuditLog log;
            try {
                log = r.flagForAudit(session.getUserId(), reason.trim(), lineItem == null ? null : lineItem.trim());
            } catch (InvalidStateTransitionException e) {
                return Result.fail("WRONG_STATE", "Cannot flag: return is " + e.getCurrentStateName());
            }
            try {
                ctx.getAuditDAO().saveFlag(r, log);
            } catch (DataAccessException e) {
                r.setState(before);
                return saveFailed(e, "Could not flag the return. Please retry.");
            }
            return Result.ok(log);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }
}
