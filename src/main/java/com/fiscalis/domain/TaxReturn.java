package com.fiscalis.domain;

import com.fiscalis.document.AuditNotice;
import com.fiscalis.state.DraftState;
import com.fiscalis.state.ReturnState;
import com.fiscalis.tax.TaxCalculator;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * An income tax return (Form 114) for one taxpayer and tax year.
 * Pattern: State (context; behaviour delegated to ReturnState).
 * GRASP: Information Expert (gross income, net payable), Creator (WealthStatement, AuditLog).
 */
public class TaxReturn {

    private final String returnId;
    private final String taxpayerId;
    private final int taxYear;
    private TaxpayerCategory incomeSourceType;
    private final List<IncomeEntry> incomeEntries = new ArrayList<>();
    private final List<WithholdingEntry> withholdingEntries = new ArrayList<>();
    private BigDecimal taxCredits = Money.ZERO;
    private BigDecimal calculatedTaxLiability;      // null until calculated
    private LocalDateTime submissionDate;
    private Boolean filerAtSubmission;              // ATL status frozen when submitted (null while Draft)
    private ReturnState state;
    private WealthStatement wealthStatement;

    // Remembered from the last calculation so getSummary() can show the breakdown.
    private TaxCalculator lastCalculator;
    private int daysLate;

    // Display only (filled by the DAO join, never saved).
    private String ownerName;
    private String ownerNtn;

    public TaxReturn(String returnId, String taxpayerId, int taxYear, TaxpayerCategory incomeSourceType) {
        this.returnId = returnId;
        this.taxpayerId = taxpayerId;
        this.taxYear = taxYear;
        this.incomeSourceType = incomeSourceType;
        this.state = new DraftState();
    }

    // ---------- Form 114 entries ----------

    /** Adds or replaces the entry for this income type. An amount of zero removes it. */
    public void addIncome(String incomeType, BigDecimal amount) {
        requireEditable();
        removeIncomeEntry(incomeType);
        if (amount != null && amount.compareTo(BigDecimal.ZERO) != 0) {
            incomeEntries.add(new IncomeEntry(incomeType, IncomeCodes.label(incomeType), Money.scale(amount)));
        }
    }

    public void removeIncome(String incomeType) {
        requireEditable();
        removeIncomeEntry(incomeType);
    }

    /** Adds or replaces the withholding of this type. An amount of zero removes it. */
    public void addWithholding(String type, BigDecimal amount) {
        requireEditable();
        removeWithholdingEntry(type);
        if (amount != null && amount.compareTo(BigDecimal.ZERO) != 0) {
            withholdingEntries.add(new WithholdingEntry(type, Money.scale(amount)));
        }
    }

    public void removeWithholding(String type) {
        requireEditable();
        removeWithholdingEntry(type);
    }

    public void setTaxCredits(BigDecimal credits) {
        requireEditable();
        this.taxCredits = Money.scale(Money.orZero(credits));
    }

    /** UC3 extension 3a: keeps the entries that also exist in the new category, drops the rest. */
    public void setIncomeSourceType(TaxpayerCategory newCategory) {
        requireEditable();
        this.incomeSourceType = newCategory;
        List<String> allowed = IncomeCodes.codesFor(newCategory);
        List<IncomeEntry> keep = new ArrayList<>();
        for (IncomeEntry e : incomeEntries) {
            if (allowed.contains(e.getIncomeType())) {
                keep.add(e);
            }
        }
        incomeEntries.clear();
        incomeEntries.addAll(keep);
    }

    private void removeIncomeEntry(String incomeType) {
        incomeEntries.removeIf(e -> e.getIncomeType().equals(incomeType));
    }

    private void removeWithholdingEntry(String type) {
        withholdingEntries.removeIf(e -> e.getType().equals(type));
    }

    private void requireEditable() {
        if (!isEditable()) {
            throw new IllegalStateException("Return is " + getStateName() + " and cannot be changed");
        }
    }

    // ---------- figures (Information Expert) ----------

    /** Sum of income entries that are not deductions. */
    public BigDecimal getGrossIncome() {
        BigDecimal total = Money.ZERO;
        for (IncomeEntry e : incomeEntries) {
            if (!e.isDeduction()) {
                total = total.add(e.getAmount());
            }
        }
        return total;
    }

    public BigDecimal getDeductions() {
        BigDecimal total = Money.ZERO;
        for (IncomeEntry e : incomeEntries) {
            if (e.isDeduction()) {
                total = total.add(e.getAmount());
            }
        }
        return total;
    }

    /** Gross minus deductions, never below zero. */
    public BigDecimal getTaxableIncome() {
        BigDecimal taxable = getGrossIncome().subtract(getDeductions());
        return taxable.signum() < 0 ? Money.ZERO : taxable;
    }

    /** Money that came in during the year (used by the wealth reconciler). Deductions are not inflows. */
    public BigDecimal getDeclaredInflows() {
        return getGrossIncome();
    }

    public BigDecimal getWithholdingTaxPaid() {
        BigDecimal total = Money.ZERO;
        for (WithholdingEntry e : withholdingEntries) {
            total = total.add(e.getAmount());
        }
        return total;
    }

    /** Runs the calculator chain (Strategy + Decorators) on the taxable income. */
    public BigDecimal calculateLiability(TaxCalculator calculator) {
        this.lastCalculator = calculator;
        this.calculatedTaxLiability = Money.scale(calculator.calculate(getTaxableIncome()));
        return calculatedTaxLiability;
    }

    /** Liability minus tax already withheld. Negative means a refund. */
    public BigDecimal getNetPayable() {
        return Money.orZero(calculatedTaxLiability).subtract(getWithholdingTaxPaid());
    }

    /**
     * Days after the filing deadline as of the given date (0 if on time).
     * The return remembers the value so the summary can show it.
     */
    public int getDaysLate(LocalDate deadline, LocalDate asOf) {
        int days = Dates.daysBetween(deadline, asOf);
        daysLate = Math.max(0, days);
        return daysLate;
    }

    public ReturnSummary getSummary() {
        List<TaxLine> lines = new ArrayList<>();
        String strategyName = "-";
        if (lastCalculator != null) {
            lines = lastCalculator.breakdown(getTaxableIncome());
            strategyName = lastCalculator.describe();
        }
        BigDecimal net = getNetPayable();
        return new ReturnSummary(getGrossIncome(), getDeductions(), getTaxableIncome(), strategyName, lines,
                Money.orZero(calculatedTaxLiability), getWithholdingTaxPaid(), taxCredits, net,
                net.signum() < 0, daysLate);
    }

    // ---------- wealth statement (Creator) ----------

    /** Creator: the return creates its wealth statement, opening balances carried from last year. */
    public WealthStatement getOrCreateWealthStatement(WealthFigures previous) {
        if (wealthStatement == null) {
            wealthStatement = new WealthStatement(UUID.randomUUID().toString(), returnId);
            if (previous != null) {
                wealthStatement.setOpeningBalances(previous.totalAssets(), previous.totalLiabilities());
            }
        }
        return wealthStatement;
    }

    public void attachWealthStatement(WealthStatement statement) {
        this.wealthStatement = statement;
    }

    // ---------- lifecycle (State pattern) ----------

    public String getStateName() {
        return state.getName();
    }

    public boolean isEditable() {
        return state.isEditable();
    }

    /**
     * Freezes the taxpayer's ATL status before submitting, so a later recalculation of this
     * submitted return still shows the non-filer surcharge the taxpayer actually paid.
     */
    public void recordFilerStatus(boolean filer) {
        this.filerAtSubmission = filer;
    }

    /** Draft returns use the taxpayer's current ATL status; submitted ones use the frozen one. */
    public boolean isFilerForCalculation(boolean taxpayerIsFilerNow) {
        if (isEditable() || filerAtSubmission == null) {
            return taxpayerIsFilerNow;
        }
        return filerAtSubmission;
    }

    /** Lateness is measured at submission for submitted returns, otherwise today. */
    public LocalDate getAsOfDate() {
        if (submissionDate != null) {
            return submissionDate.toLocalDate();
        }
        return Dates.today();
    }

    /** Draft -> Submitted. The state object decides whether this is legal. */
    public void submit() {
        state.submit(this);
        submissionDate = Dates.now();
    }

    /** Submitted -> Under Audit. Creator: returns the new AuditLog entry. */
    public AuditLog flagForAudit(String officerId, String reason, String lineItem) {
        state.flagForAudit(this);
        return new AuditLog(UUID.randomUUID().toString(), returnId, officerId, reason, lineItem, Dates.now());
    }

    /** Under Audit -> Notice Issued. */
    public void issueNotice(AuditNotice notice) {
        state.issueNotice(this);
    }

    public void setState(ReturnState newState) {
        this.state = newState;
    }

    // ---------- restore methods (used only by DAOs when rebuilding from rows) ----------

    public void restoreLiability(BigDecimal liability) {
        this.calculatedTaxLiability = liability;
    }

    public void restoreSubmissionDate(LocalDateTime date) {
        this.submissionDate = date;
    }

    public void restoreFilerAtSubmission(Boolean filer) {
        this.filerAtSubmission = filer;
    }

    public void restoreTaxCredits(BigDecimal credits) {
        this.taxCredits = Money.scale(Money.orZero(credits));
    }

    public void restoreOwner(String name, String ntn) {
        this.ownerName = name;
        this.ownerNtn = ntn;
    }

    // ---------- getters ----------

    public String getReturnId() { return returnId; }
    public String getTaxpayerId() { return taxpayerId; }
    public int getTaxYear() { return taxYear; }
    public TaxpayerCategory getIncomeSourceType() { return incomeSourceType; }
    public List<IncomeEntry> getIncomeEntries() { return new ArrayList<>(incomeEntries); }
    public List<WithholdingEntry> getWithholdingEntries() { return new ArrayList<>(withholdingEntries); }
    public BigDecimal getTaxCredits() { return taxCredits; }
    public BigDecimal getCalculatedTaxLiability() { return calculatedTaxLiability; }
    public LocalDateTime getSubmissionDate() { return submissionDate; }
    public Boolean getFilerAtSubmission() { return filerAtSubmission; }
    public ReturnState getState() { return state; }
    public WealthStatement getWealthStatement() { return wealthStatement; }
    public String getOwnerName() { return ownerName; }
    public String getOwnerNtn() { return ownerNtn; }

    public BigDecimal getIncomeAmount(String incomeType) {
        for (IncomeEntry e : incomeEntries) {
            if (e.getIncomeType().equals(incomeType)) {
                return e.getAmount();
            }
        }
        return null;
    }

    public BigDecimal getWithholdingAmount(String type) {
        for (WithholdingEntry e : withholdingEntries) {
            if (e.getType().equals(type)) {
                return e.getAmount();
            }
        }
        return null;
    }
}
