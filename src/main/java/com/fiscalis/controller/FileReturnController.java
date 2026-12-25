package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.Form114View;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.IncomeCodes;
import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.domain.WithholdingCodes;
import com.fiscalis.payroll.Employee;
import com.fiscalis.payroll.SalaryIncomeSource;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * UC3 File Income Tax Return (Form 114). GRASP: Controller.
 * Holds the in-memory TaxReturn of the open form; every change recalculates the summary.
 * Follows Deliverable 5, Sequence Diagram UC3.
 */
public class FileReturnController extends BaseController {

    private Taxpayer taxpayer;
    private TaxReturn taxReturn;
    private TaxRateConfig config;          // loaded once on open; recalculation is then pure in-memory
    private boolean configMissing;
    private boolean dirty;

    public FileReturnController(AppContext ctx) {
        super(ctx);
    }

    public Result<Form114View> openForm114(int taxYear) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            taxpayer = ctx.getUserDAO().findTaxpayerById(effectiveTaxpayerId());
            if (taxpayer == null || !taxpayer.hasNtn() || taxpayer.getCategory() == null) {
                return Result.fail("NO_DRAFT", "Register your NTN first");
            }
            taxReturn = ctx.getTaxReturnDAO().findDraft(taxpayer.getUserId(), taxYear);
            boolean isNew = false;
            if (taxReturn == null) {
                taxReturn = taxpayer.startReturn(taxYear);      // Creator
                taxReturn.restoreOwner(taxpayer.getFullName(), taxpayer.getNtn());
                isNew = true;
            }
            config = recalculate(taxReturn, taxpayer);
            configMissing = config == null;
            if (configMissing) {
                System.err.println("No tax configuration for " + taxYear);
            }
            dirty = false;
            return Result.ok(buildView(isNew));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<ReturnSummary> enterIncome(String incomeCode, BigDecimal amount) {
        Result<ReturnSummary> check = checkEditable();
        if (check != null) {
            return check;
        }
        if (!IncomeCodes.codesFor(taxReturn.getIncomeSourceType()).contains(incomeCode)) {
            return Result.fail("INVALID_FIELDS", incomeCode + ": not part of this category");
        }
        if (amount != null && amount.signum() < 0) {
            return Result.fail("INVALID_AMOUNT", incomeCode + ": Amount cannot be negative");
        }
        taxReturn.addIncome(incomeCode, amount);
        return changed();
    }

    public Result<ReturnSummary> enterWithholding(String code, BigDecimal amount) {
        Result<ReturnSummary> check = checkEditable();
        if (check != null) {
            return check;
        }
        if (!WithholdingCodes.isKnown(code)) {
            return Result.fail("INVALID_FIELDS", code + ": unknown withholding type");
        }
        if (amount != null && amount.signum() < 0) {
            return Result.fail("INVALID_AMOUNT", code + ": Amount cannot be negative");
        }
        taxReturn.addWithholding(code, amount);
        return changed();
    }

    public Result<ReturnSummary> setTaxCredits(BigDecimal amount) {
        Result<ReturnSummary> check = checkEditable();
        if (check != null) {
            return check;
        }
        if (amount != null && amount.signum() < 0) {
            return Result.fail("INVALID_AMOUNT", "credits: Amount cannot be negative");
        }
        taxReturn.setTaxCredits(amount);
        return changed();
    }

    /** UC3 extension 3a: the factory will choose another strategy on the next recalculation. */
    public Result<ReturnSummary> changeCategory(TaxpayerCategory category) {
        Result<ReturnSummary> check = checkEditable();
        if (check != null) {
            return check;
        }
        taxReturn.setIncomeSourceType(category);
        return changed();
    }

    /** Leaves an entry (income or withholding code) out of the totals, e.g. when the field is cleared. */
    public Result<ReturnSummary> clearEntry(String code) {
        Result<ReturnSummary> check = checkEditable();
        if (check != null) {
            return check;
        }
        if (WithholdingCodes.isKnown(code)) {
            taxReturn.removeWithholding(code);
        } else {
            taxReturn.removeIncome(code);
        }
        return changed();
    }

    /**
     * Phase 6 payroll hook: fills the salary section from any SalaryIncomeSource
     * (the Deliverable 4 Employee classes implement it).
     */
    public Result<ReturnSummary> importSalary(SalaryIncomeSource source) {
        Result<ReturnSummary> r = enterIncome(IncomeCodes.SALARY_BASIC, source.getAnnualGrossIncome());
        if (!r.isOk()) {
            return r;
        }
        enterIncome(IncomeCodes.SALARY_ALLOWANCES, BigDecimal.ZERO);
        return enterWithholding(WithholdingCodes.SALARY_TAX_DEDUCTED, source.getWithholdingTax());
    }

    /** The Deliverable 4 sample employees offered by the "Import from payroll" dialog. */
    public List<Employee> payrollEmployees() {
        return ctx.getPayrollService().getEmployees();
    }

    public Result<Void> saveDraft() {
        if (taxReturn == null) {
            return Result.fail("NO_DRAFT", "Open Form 114 first");
        }
        if (!taxReturn.isEditable()) {
            return Result.fail("NOT_EDITABLE", "This return is " + taxReturn.getStateName() + " and locked for editing");
        }
        try {
            ctx.getTaxReturnDAO().save(taxReturn);
            dirty = false;
            logAction("SAVE_FORM_114");
            return Result.ok(null);
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not save the draft. Please retry.");
        }
    }

    /** UC3 extension 7a: forget unsaved changes. */
    public void discardDraft() {
        taxReturn = null;
        dirty = false;
    }

    public boolean hasUnsavedChanges() {
        return dirty;
    }

    public TaxReturn getTaxReturn() {
        return taxReturn;
    }

    /** Null when the change may go ahead, otherwise the failure to return. */
    private Result<ReturnSummary> checkEditable() {
        if (taxReturn == null) {
            return Result.fail("NO_DRAFT", "Open Form 114 first");
        }
        if (!taxReturn.isEditable()) {
            return Result.fail("NOT_EDITABLE", "This return is " + taxReturn.getStateName() + " and locked for editing");
        }
        if (configMissing) {
            return Result.fail("NO_CONFIG", "No tax configuration for " + taxReturn.getTaxYear());
        }
        return null;
    }

    /** Recalculates with the cached config: no database access, so it can run on every keystroke. */
    private Result<ReturnSummary> changed() {
        dirty = true;
        recalculate(taxReturn, taxpayer, config);
        return Result.ok(taxReturn.getSummary());
    }

    private Form114View buildView(boolean isNew) {
        return new Form114View(taxReturn, taxReturn.getSummary(), Arrays.asList(TaxpayerCategory.values()),
                taxReturn.isEditable(), configMissing, taxpayer.isFiler(), isNew);
    }

    /** Money helper for the UI: current amount of a code in the open return (null if none). */
    public BigDecimal amountFor(String code) {
        if (taxReturn == null) {
            return null;
        }
        if (WithholdingCodes.isKnown(code)) {
            return taxReturn.getWithholdingAmount(code);
        }
        return taxReturn.getIncomeAmount(code);
    }

    public BigDecimal getTaxCredits() {
        return taxReturn == null ? Money.ZERO : taxReturn.getTaxCredits();
    }
}
