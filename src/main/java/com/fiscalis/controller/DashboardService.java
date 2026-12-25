package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.DashboardView;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.domain.FbrOfficer;
import com.fiscalis.domain.IncomeEntry;
import com.fiscalis.domain.UserRole;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only summary for the taxpayer dashboard (S2). Changes nothing. */
public class DashboardService extends BaseController {

    public DashboardService(AppContext ctx) {
        super(ctx);
    }

    public Result<DashboardView> load(int taxYear) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            Taxpayer t = ctx.getUserDAO().findTaxpayerById(effectiveTaxpayerId());
            TaxReturn r = ctx.getTaxReturnDAO().findDraft(t.getUserId(), taxYear);
            TaxRateConfig cfg = ctx.getTaxConfigDAO().getConfig(taxYear);
            LocalDate deadline = cfg == null ? null : cfg.getFilingDeadline();
            int daysToDeadline = deadline == null ? 0 : Dates.daysBetween(Dates.today(), deadline);

            String stateName = null;
            BigDecimal net = null;
            String wealthStatus = "NOT_STARTED";
            BigDecimal variance = null;
            Map<String, BigDecimal> income = new LinkedHashMap<>();
            boolean form116Saved = false;
            boolean paid = false;
            if (r != null) {
                stateName = r.getStateName();
                if (cfg != null) {
                    recalculate(r, t, cfg);
                }
                net = r.getNetPayable();
                for (IncomeEntry e : r.getIncomeEntries()) {
                    if (!e.isDeduction()) {
                        income.put(e.getDescription(), e.getAmount());
                    }
                }
                WealthStatement ws = ctx.getWealthDAO().findStatement(r.getReturnId());
                if (ws != null) {
                    form116Saved = true;
                    variance = ws.getReconciledVariance();
                    wealthStatus = ws.isBalanced() ? "BALANCED" : "GAP";
                }
                for (PaymentSlip s : ctx.getPaymentSlipDAO().findByReturn(r.getReturnId())) {
                    if (s.isPaid()) {
                        paid = true;
                    }
                }
            }
            String firstName = t.getFullName().split(" ")[0];
            return Result.ok(new DashboardView(firstName, taxYear, t.hasNtn(), t.getNtn(), t.getAtlStatus(), stateName,
                    net, wealthStatus, variance, deadline, daysToDeadline, income, r != null, form116Saved,
                    r != null && !r.isEditable(), paid));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Tax years in the top bar's year box (from tax_rate_config). */
    public Result<List<Integer>> availableYears() {
        try {
            return Result.ok(ctx.getTaxConfigDAO().getAvailableYears());
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Officer code and designation for the top bar. */
    public Result<FbrOfficer> officerProfile() {
        Result<Void> access = requireRole(UserRole.FBR_OFFICER);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            return Result.ok((FbrOfficer) ctx.getUserDAO().findById(session.getUserId()));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** NTN badge and ATL pill in the top bar. */
    public Result<Taxpayer> currentTaxpayer() {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            return Result.ok(ctx.getUserDAO().findTaxpayerById(effectiveTaxpayerId()));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }
}
