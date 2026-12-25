package com.fiscalis.document;

import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;

/** Computerised Payment Receipt issued after a successful payment. */
public class CprReceipt extends GeneratedDocument {

    private final String cprNumber;
    private final BigDecimal amountPaid;
    private final LocalDateTime paymentDate;
    private final String psid;
    private final String ntn;
    private final int taxYear;
    private final PaymentMethod method;
    private final String reference;

    public CprReceipt(String cprNumber, BigDecimal amountPaid, LocalDateTime paymentDate, String psid,
                      String ntn, int taxYear, PaymentMethod method, String reference) {
        super(cprNumber, paymentDate);
        this.cprNumber = cprNumber;
        this.amountPaid = amountPaid;
        this.paymentDate = paymentDate;
        this.psid = psid;
        this.ntn = ntn;
        this.taxYear = taxYear;
        this.method = method;
        this.reference = reference;
    }

    @Override
    public String render() {
        return "COMPUTERISED PAYMENT RECEIPT\n"
                + "CPR: " + cprNumber + "\n"
                + "PSID: " + psid + "\n"
                + "Amount paid: " + Money.formatPkr(amountPaid) + "\n"
                + "Paid on: " + Dates.format(paymentDate);
    }

    @Override
    protected String pdfTitle() {
        return "Computerised Payment Receipt";
    }

    @Override
    protected LinkedHashMap<String, String> pdfRows() {
        LinkedHashMap<String, String> rows = new LinkedHashMap<>();
        rows.put("CPR number", cprNumber);
        rows.put("PSID", psid);
        rows.put("NTN", ntn == null ? "-" : ntn);
        rows.put("Tax year", String.valueOf(taxYear));
        rows.put("Amount paid", Money.formatPkr(amountPaid));
        rows.put("Paid on", Dates.format(paymentDate));
        rows.put("Method", method == null ? "-" : method.label());
        rows.put("Bank reference", reference == null ? "-" : reference);
        return rows;
    }

    @Override
    protected String pdfFileName() {
        return cprNumber + ".pdf";
    }

    public String getCprNumber() { return cprNumber; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public String getPsid() { return psid; }
    public String getNtn() { return ntn; }
    public int getTaxYear() { return taxYear; }
    public PaymentMethod getMethod() { return method; }
    public String getReference() { return reference; }
}
