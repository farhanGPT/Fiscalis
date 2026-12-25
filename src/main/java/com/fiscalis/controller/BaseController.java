package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.UserRole;
import com.fiscalis.tax.TaxCalculator;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.util.ActionLogger;
import com.fiscalis.util.Result;

/**
 * Shared plumbing of the 12 use case controllers: session, role checks, consultant client
 * context, action logging and turning database exceptions into results.
 * GRASP: Controller (base). Controllers are created per screen visit.
 */
public abstract class BaseController {

    protected final AppContext ctx;
    protected final Session session;
    protected final ActionLogger logger;

    protected BaseController(AppContext ctx) {
        this.ctx = ctx;
        this.session = ctx.getCurrentSession();
        this.logger = ctx.getActionLogger();
    }

    /** Whose data is being worked on (the open client for a consultant). */
    protected String effectiveTaxpayerId() {
        return session.getEffectiveTaxpayerId();
    }

    /** FORBIDDEN when nobody is logged in or the role is not one of the allowed ones. */
    protected Result<Void> requireRole(UserRole... allowed) {
        if (session == null) {
            return Result.fail("FORBIDDEN", "Please sign in first");
        }
        for (UserRole role : allowed) {
            if (session.getRole() == role) {
                return Result.ok(null);
            }
        }
        return Result.fail("FORBIDDEN", "This action is not available for a " + session.getRole().label());
    }

    /** A consultant must open a client before doing taxpayer work. */
    protected boolean needsClient() {
        return session.getRole() == UserRole.CONSULTANT && session.getActingClientId() == null;
    }

    /** Role check for taxpayer work: a taxpayer, or a consultant with a client open. */
    protected Result<Void> requireTaxpayerWork() {
        Result<Void> access = requireRole(UserRole.TAXPAYER, UserRole.CONSULTANT);
        if (!access.isOk()) {
            return access;
        }
        if (needsClient()) {
            return Result.fail("NO_CLIENT_SELECTED", "Open a client from the Firm Dashboard first");
        }
        return Result.ok(null);
    }

    /** A return may only be touched by its owner (or the consultant acting for the owner). */
    protected boolean ownsReturn(TaxReturn r) {
        return r != null && r.getTaxpayerId().equals(effectiveTaxpayerId());
    }

    /** Records consultant actions with the client they were done for. */
    protected void logAction(String action) {
        if (session != null && session.isActingForClient()) {
            logger.log(session.getUserId(), session.getActingClientId(), action);
        }
    }

    /**
     * Recalculates the liability as in the UC3 sequence diagram:
     * config -> days late -> factory builds the calculator chain -> return.calculateLiability.
     * Returns null when the year has no tax configuration (caller reports NO_CONFIG).
     */
    protected TaxRateConfig recalculate(TaxReturn r, Taxpayer owner) {
        TaxRateConfig cfg = ctx.getTaxConfigDAO().getConfig(r.getTaxYear());
        if (cfg == null) {
            return null;
        }
        recalculate(r, owner, cfg);
        return cfg;
    }

    /** Same, with a config already loaded (pure in-memory, fast enough for every keystroke). */
    protected void recalculate(TaxReturn r, Taxpayer owner, TaxRateConfig cfg) {
        int daysLate = r.getDaysLate(cfg.getFilingDeadline(), r.getAsOfDate());
        boolean filer = r.isFilerForCalculation(owner.isFiler());
        TaxCalculator calculator = ctx.getTaxStrategyFactory()
                .createCalculator(r.getIncomeSourceType(), cfg, filer, daysLate, r.getTaxCredits());
        r.calculateLiability(calculator);
    }

    protected <T> Result<T> dbError(DataAccessException e) {
        System.err.println("Database error: " + e.getMessage());
        return Result.fail("DB_ERROR", "Cannot reach the database. Please try again.");
    }

    protected <T> Result<T> saveFailed(DataAccessException e, String message) {
        System.err.println("Save failed: " + e.getMessage());
        return Result.fail("SAVE_FAILED", message);
    }
}
