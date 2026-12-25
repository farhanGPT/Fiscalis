package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.SubmissionAck;
import com.fiscalis.controller.view.SubmitChecklist;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.WealthStatement;
import com.fiscalis.document.PdfFile;
import com.fiscalis.document.PdfWriter;
import com.fiscalis.state.InvalidStateTransitionException;
import com.fiscalis.state.ReturnState;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;
import com.fiscalis.util.Result;
import com.fiscalis.wealth.ReconciliationResult;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * UC7 Submit Return. GRASP: Controller. Submission is one transaction (saveSubmission);
 * on failure the in-memory state goes back to Draft. Follows Deliverable 5, Sequence Diagram UC7.
 */
public class SubmitReturnController extends BaseController {

    private TaxReturn taxReturn;
    private Taxpayer taxpayer;
    private SubmissionAck lastAck;

    public SubmitReturnController(AppContext ctx) {
        super(ctx);
    }

    /** ADD for S6: checklist of the selected year's return (no state change). */
    public Result<SubmitChecklist> openSubmit(int taxYear) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            Taxpayer owner = ctx.getUserDAO().findTaxpayerById(effectiveTaxpayerId());
            TaxReturn r = ctx.getTaxReturnDAO().findDraft(effectiveTaxpayerId(), taxYear);
            if (r == null || owner == null) {
                return Result.fail("NO_DRAFT", "No return for " + taxYear + " yet. Start Form 114 first.");
            }
            boolean form114Complete = ctx.getReturnValidator().validate(r).isEmpty();
            WealthStatement ws = ctx.getWealthDAO().findStatement(r.getReturnId());
            boolean balanced = false;
            BigDecimal variance = null;
            if (ws != null && !r.getIncomeEntries().isEmpty()) {
                ReconciliationResult result = ctx.getWealthReconciler().reconcile(ws, r.getDeclaredInflows());
                balanced = result.isBalanced();
                variance = result.getVariance();
            }
            ReturnSummary summary = null;
            if (recalculate(r, owner) != null) {
                summary = r.getSummary();
            }
            return Result.ok(new SubmitChecklist(r.getReturnId(), taxYear, r.getStateName(), form114Complete,
                    ws != null, balanced, variance, summary));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Validates and shows the final summary. Does not change the state. */
    public Result<ReturnSummary> submitReturn(String returnId) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(returnId);
            if (!ownsReturn(r)) {
                return Result.fail("NOT_FOUND", "Return not found");
            }
            if (!r.isEditable()) {
                return Result.fail("NOT_DRAFT", "Return is " + r.getStateName());
            }
            Taxpayer owner = ctx.getUserDAO().findTaxpayerById(r.getTaxpayerId());
            if (recalculate(r, owner) == null) {
                return Result.fail("NO_CONFIG", "No tax configuration for " + r.getTaxYear());
            }
            List<String> errors = ctx.getReturnValidator().validate(r);
            if (!errors.isEmpty()) {
                return Result.fail("VALIDATION_ERRORS", errors);
            }
            WealthStatement ws = ctx.getWealthDAO().findStatement(returnId);
            if (ws == null) {
                return Result.fail("NOT_BALANCED", "Prepare and save the wealth statement (Form 116) first");
            }
            ReconciliationResult result = ctx.getWealthReconciler().reconcile(ws, r.getDeclaredInflows());
            ws.markReconciled(result.getVariance(), result.isBalanced());
            if (!ws.isBalanced()) {
                return Result.fail("NOT_BALANCED", "Wealth statement is not balanced (gap "
                        + Money.formatSignedPkr(result.getVariance()) + ")");
            }
            this.taxReturn = r;
            this.taxpayer = owner;
            return Result.ok(r.getSummary());
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<SubmissionAck> confirmSubmission(boolean declarationAccepted) {
        if (taxReturn == null) {
            return Result.fail("NO_DRAFT", "Choose a return to submit first");
        }
        if (!declarationAccepted) {
            return Result.fail("CANCELLED", "Submission cancelled. The return stays Draft.");
        }
        ReturnState before = taxReturn.getState();
        AtlStatus atlBefore = taxpayer.getAtlStatus();
        try {
            taxReturn.recordFilerStatus(taxpayer.isFiler());
            taxReturn.submit();                          // DraftState creates SubmittedState
            taxpayer.updateAtlStatus(taxReturn);         // now FILER
            ctx.getTaxReturnDAO().saveSubmission(taxReturn, taxpayer);
        } catch (InvalidStateTransitionException e) {
            return Result.fail("NOT_DRAFT", "Return is " + e.getCurrentStateName());
        } catch (DataAccessException e) {
            taxReturn.setState(before);
            taxReturn.restoreSubmissionDate(null);
            taxReturn.restoreFilerAtSubmission(null);
            taxpayer.restoreAtlStatus(atlBefore);
            return saveFailed(e, "Could not submit. Return stays Draft.");
        }
        logAction("SUBMIT_RETURN");
        BigDecimal net = taxReturn.getNetPayable();
        lastAck = new SubmissionAck(taxReturn.getReturnId(), taxReturn.getTaxYear(), taxReturn.getSubmissionDate(),
                taxpayer.getAtlStatus(), net, net.signum() > 0, taxpayer.getFullName(), taxpayer.getNtn());
        return Result.ok(lastAck);
    }

    /** ADD: PDF acknowledgement of the last submission ("Print acknowledgement"). */
    public Result<PdfFile> exportAcknowledgement() {
        if (lastAck == null) {
            return Result.fail("NOT_FOUND", "Nothing has been submitted yet");
        }
        LinkedHashMap<String, String> rows = new LinkedHashMap<>();
        rows.put("Taxpayer", lastAck.taxpayerName());
        rows.put("NTN", lastAck.ntn());
        rows.put("Tax year", String.valueOf(lastAck.taxYear()));
        rows.put("Submitted on", Dates.format(lastAck.submissionDateTime()));
        rows.put("Return ID", lastAck.returnId());
        rows.put("ATL status", lastAck.newAtlStatus().label());
        rows.put(lastAck.netPayable().signum() < 0 ? "Refundable" : "Net payable",
                Money.formatPkr(lastAck.netPayable().abs()));
        try {
            byte[] bytes = PdfWriter.write("Acknowledgement of Return Submission", rows,
                    "Your income tax return (Form 114) and wealth statement (Form 116) have been received. "
                    + "Keep this acknowledgement for your records.",
                    "Generated by Fiscalis on " + Dates.format(Dates.now()) + ".");
            return Result.ok(new PdfFile(bytes, "Acknowledgement-TY" + lastAck.taxYear() + ".pdf"));
        } catch (RuntimeException e) {
            return Result.fail("DOC_FAILED", "Could not create the PDF. Please retry.");
        }
    }
}
