package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.PaymentOptions;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.document.CprReceipt;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.document.PdfFile;
import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.payment.GatewayResponse;
import com.fiscalis.payment.PaymentGateway;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;

import java.util.Arrays;

/**
 * UC9 Pay Tax (simulated payment). GRASP: Controller, Low Coupling (the bank is only known
 * through the PaymentGateway interface). Follows Deliverable 5, Sequence Diagram UC9.
 */
public class PaymentController extends BaseController {

    private PaymentSlip slip;
    private CprReceipt receipt;

    public PaymentController(AppContext ctx) {
        super(ctx);
    }

    public Result<PaymentOptions> payNow(String psid) {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            PaymentSlip found = ctx.getPaymentSlipDAO().findByPsid(psid);
            if (found == null || !ownsReturn(ctx.getTaxReturnDAO().findById(found.getReturnId()))) {
                return Result.fail("NOT_FOUND", "Slip not found");
            }
            slip = found;
            if (slip.isPaid()) {
                receipt = ctx.getDocumentFactory().receiptFor(slip);
                return Result.failWithValue("ALREADY_PAID", options(receipt),
                        "Already paid. CPR " + slip.getCprNumber());
            }
            if (slip.isPendingReconciliation()) {
                return Result.fail("PENDING_RECONCILIATION", "Payment pending reconciliation; second payment blocked");
            }
            return Result.ok(options(null));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Runs the (slow) gateway call; the UI calls this from a background Task. */
    public Result<CprReceipt> confirmPayment(PaymentMethod method) {
        if (slip == null) {
            return Result.fail("NOT_FOUND", "Choose a slip to pay first");
        }
        if (slip.isPaid()) {
            return Result.fail("ALREADY_PAID", "Already paid. CPR " + slip.getCprNumber());
        }
        if (method == null) {
            return Result.fail("INVALID_FIELDS", "Choose a payment method");
        }
        PaymentGateway gateway = ctx.getPaymentGateway();
        GatewayResponse response = gateway.pay(slip.getPsidNumber(), slip.getAmountDue(), method);
        if (!response.success()) {
            return Result.fail("DECLINED", "Payment declined: " + response.reason());
        }
        slip.markPaid(Dates.now());
        slip.recordPaymentDetails(method, response.reference());
        CprReceipt newReceipt = ctx.getDocumentFactory().createCprReceipt(slip);
        try {
            ctx.getPaymentSlipDAO().savePayment(slip, newReceipt);
        } catch (DataAccessException e) {
            // The bank took the money but we could not record it: block further payments on this PSID.
            System.err.println("Payment recorded at bank but not saved: " + e.getMessage());
            try {
                ctx.getPaymentSlipDAO().markPendingReconciliation(slip.getPsidNumber());
            } catch (DataAccessException ignored) {
                System.err.println("Could not mark the slip pending reconciliation");
            }
            return Result.fail("PENDING_RECONCILIATION",
                    "Payment pending reconciliation; second payment blocked. Bank reference " + response.reference());
        }
        receipt = newReceipt;
        logAction("PAY_TAX");
        return Result.ok(receipt);
    }

    public Result<PdfFile> downloadCpr() {
        if (receipt == null) {
            return Result.fail("NOT_FOUND", "There is no receipt yet");
        }
        try {
            return Result.ok(receipt.exportPdf());
        } catch (RuntimeException e) {
            return Result.fail("DOC_FAILED", "Could not create the PDF. Please retry.");
        }
    }

    /** UC9 extension: the user closed the dialog; the PSID stays UNPAID. */
    public void cancelPayment() {
        slip = null;
    }

    private PaymentOptions options(CprReceipt existing) {
        return new PaymentOptions(slip.getPsidNumber(), slip.getAmountDue(),
                Arrays.asList(PaymentMethod.values()), existing);
    }
}
