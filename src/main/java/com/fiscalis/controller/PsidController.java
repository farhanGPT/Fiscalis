package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.PsidView;
import com.fiscalis.controller.view.ReturnRow;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.dao.DuplicateKeyException;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.document.PdfFile;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.util.Result;

import java.util.ArrayList;
import java.util.List;

/**
 * UC8 Generate PSID Payment Slip. GRASP: Controller. The DocumentFactory creates the slip.
 * Follows Deliverable 5, Sequence Diagram UC8.
 */
public class PsidController extends BaseController {

    private static final int MAX_PSID_ATTEMPTS = 5;
    private TaxReturn taxReturn;
    private PaymentSlip existingUnpaid;

    public PsidController(AppContext ctx) {
        super(ctx);
    }

    /** ADD for S7: the taxpayer's returns (left table). */
    public Result<List<ReturnRow>> listReturns() {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            List<ReturnRow> rows = new ArrayList<>();
            for (TaxReturn r : ctx.getTaxReturnDAO().findReturnsForTaxpayer(effectiveTaxpayerId())) {
                rows.add(new ReturnRow(r.getReturnId(), r.getTaxYear(), r.getStateName(), r.getNetPayable(),
                        new ArrayList<>()));
            }
            return Result.ok(rows);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<PsidView> selectReturn(String returnId) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(returnId);
            if (!ownsReturn(r)) {
                return Result.fail("NOT_FOUND", "Return not found");
            }
            taxReturn = r;
            return Result.ok(view());
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<PaymentSlip> generatePsid() {
        if (taxReturn == null) {
            return Result.fail("NOT_FOUND", "Select a return first");
        }
        if (taxReturn.isEditable()) {
            return Result.fail("NOT_SUBMITTED", "Submit the return first");
        }
        if (taxReturn.getNetPayable().signum() <= 0) {
            return Result.fail("NO_PAYMENT_DUE", "No PSID needed: nothing is payable for this return");
        }
        try {
            existingUnpaid = null;
            for (PaymentSlip s : ctx.getPaymentSlipDAO().findByReturn(taxReturn.getReturnId())) {
                if (s.isPaid()) {
                    return Result.fail("NO_PAYMENT_DUE", "Tax for this return is already paid (CPR " + s.getCprNumber() + ")");
                }
                if (s.isPendingReconciliation()) {
                    return Result.fail("PENDING_RECONCILIATION", "A payment for this return is pending reconciliation");
                }
                existingUnpaid = s;
            }
            if (existingUnpaid != null) {
                return Result.failWithValue("UNPAID_EXISTS", existingUnpaid,
                        "An unpaid slip already exists (PSID " + existingUnpaid.getPsidNumber() + ")");
            }
            return createSlip();
        } catch (DataAccessException e) {
            return saveFailed(e, "No slip issued. Please retry.");
        }
    }

    /** UC8 3a option 1: keep using the existing unpaid slip. */
    public Result<PaymentSlip> reuseExisting() {
        if (existingUnpaid == null) {
            return Result.fail("NOT_FOUND", "There is no unpaid slip to reuse");
        }
        return Result.ok(existingUnpaid);
    }

    /** UC8 3a option 2: cancel the unpaid slip and issue a new one. */
    public Result<PaymentSlip> cancelAndGenerateNew() {
        if (existingUnpaid == null) {
            return Result.fail("NOT_FOUND", "There is no unpaid slip to cancel");
        }
        try {
            ctx.getPaymentSlipDAO().deleteUnpaid(existingUnpaid.getPsidNumber());
            existingUnpaid = null;
            return createSlip();
        } catch (DataAccessException e) {
            return saveFailed(e, "No slip issued. Please retry.");
        }
    }

    /** A generated PSID may already exist: try a new one, up to 5 times. */
    private Result<PaymentSlip> createSlip() {
        for (int attempt = 1; attempt <= MAX_PSID_ATTEMPTS; attempt++) {
            PaymentSlip slip = ctx.getDocumentFactory().createPaymentSlip(taxReturn);
            if (ctx.getPaymentSlipDAO().existsPsid(slip.getPsidNumber())) {
                continue;
            }
            try {
                ctx.getPaymentSlipDAO().save(slip);
                logAction("GENERATE_PSID");
                return Result.ok(slip);
            } catch (DuplicateKeyException e) {
                System.err.println("PSID collision, retrying");
            }
        }
        return Result.fail("SAVE_FAILED", "No slip issued. Please retry.");
    }

    public Result<PdfFile> exportSlipPdf(String psid) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            PaymentSlip slip = ctx.getPaymentSlipDAO().findByPsid(psid);
            if (slip == null || !ownsReturn(ctx.getTaxReturnDAO().findById(slip.getReturnId()))) {
                return Result.fail("NOT_FOUND", "Slip not found");
            }
            return Result.ok(slip.exportPdf());
        } catch (DataAccessException e) {
            return dbError(e);
        } catch (RuntimeException e) {
            return Result.fail("DOC_FAILED", "Could not create the PDF. Please retry.");
        }
    }

    private PsidView view() {
        List<PaymentSlip> slips = ctx.getPaymentSlipDAO().findByReturn(taxReturn.getReturnId());
        return new PsidView(taxReturn.getReturnId(), taxReturn.getTaxYear(), taxReturn.getStateName(),
                taxReturn.getNetPayable(), slips);
    }
}
