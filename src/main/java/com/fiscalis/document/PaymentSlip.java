package com.fiscalis.document;

import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.domain.PaymentStatus;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;

/**
 * Payment slip with a 17-digit PSID. Amount due is fixed when the slip is generated.
 * GRASP: Information Expert (isPaid).
 */
public class PaymentSlip extends GeneratedDocument {

    private final String psidNumber;
    private final BigDecimal amountDue;
    private final LocalDate dueDate;
    private final String returnId;
    private final String ntn;
    private final int taxYear;
    private PaymentStatus paymentStatus;
    private LocalDateTime paymentDate;
    private PaymentMethod paymentMethod;
    private String gatewayReference;
    private String cprNumber;

    public PaymentSlip(String slipId, LocalDateTime issuedDate, String psidNumber, BigDecimal amountDue,
                       LocalDate dueDate, String returnId, String ntn, int taxYear, PaymentStatus status) {
        super(slipId, issuedDate);
        this.psidNumber = psidNumber;
        this.amountDue = Money.scale(amountDue);
        this.dueDate = dueDate;
        this.returnId = returnId;
        this.ntn = ntn;
        this.taxYear = taxYear;
        this.paymentStatus = status;
    }

    public boolean isPaid() {
        return paymentStatus == PaymentStatus.PAID;
    }

    public boolean isPendingReconciliation() {
        return paymentStatus == PaymentStatus.PENDING_RECONCILIATION;
    }

    public void markPaid(LocalDateTime paidOn) {
        this.paymentStatus = PaymentStatus.PAID;
        this.paymentDate = paidOn;
    }

    public void recordPaymentDetails(PaymentMethod method, String reference) {
        this.paymentMethod = method;
        this.gatewayReference = reference;
    }

    /** Called by DocumentFactory when the CPR receipt for this slip is created. */
    public void recordReceipt(String newCprNumber) {
        this.cprNumber = newCprNumber;
    }

    /** Used by the DAO when rebuilding a paid slip. */
    public void restorePayment(PaymentStatus status, LocalDateTime paidOn, PaymentMethod method,
                               String reference, String cpr) {
        this.paymentStatus = status;
        this.paymentDate = paidOn;
        this.paymentMethod = method;
        this.gatewayReference = reference;
        this.cprNumber = cpr;
    }

    /** "10 2026 1234 5678 901" style grouping for display. */
    public String getFormattedPsid() {
        return psidNumber.substring(0, 2) + " " + psidNumber.substring(2, 6) + " "
                + psidNumber.substring(6, 10) + " " + psidNumber.substring(10, 14) + " " + psidNumber.substring(14);
    }

    @Override
    public String render() {
        return "PAYMENT SLIP (PSID)\n"
                + "PSID: " + getFormattedPsid() + "\n"
                + "NTN: " + ntn + "\n"
                + "Tax year: " + taxYear + "\n"
                + "Amount due: " + Money.formatPkr(amountDue) + "\n"
                + "Due date: " + Dates.format(dueDate) + "\n"
                + "Status: " + paymentStatus.label();
    }

    @Override
    protected String pdfTitle() {
        return "Payment Slip - PSID " + getFormattedPsid();
    }

    @Override
    protected LinkedHashMap<String, String> pdfRows() {
        LinkedHashMap<String, String> rows = new LinkedHashMap<>();
        rows.put("PSID", psidNumber);
        rows.put("NTN", ntn);
        rows.put("Tax year", String.valueOf(taxYear));
        rows.put("Amount due", Money.formatPkr(amountDue));
        rows.put("Issued", Dates.format(getIssuedDate()));
        rows.put("Due date", Dates.format(dueDate));
        rows.put("Status", paymentStatus.label());
        return rows;
    }

    @Override
    protected String pdfBody() {
        return "Pay this amount through Online Banking or an ATM of any authorised bank before the due date, "
                + "quoting the PSID above. A Computerised Payment Receipt (CPR) is issued once payment succeeds.";
    }

    @Override
    protected String pdfFileName() {
        return "PSID-" + psidNumber + ".pdf";
    }

    public String getPsidNumber() { return psidNumber; }
    public BigDecimal getAmountDue() { return amountDue; }
    public LocalDate getDueDate() { return dueDate; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public String getReturnId() { return returnId; }
    public String getNtn() { return ntn; }
    public int getTaxYear() { return taxYear; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getGatewayReference() { return gatewayReference; }
    public String getCprNumber() { return cprNumber; }
}
