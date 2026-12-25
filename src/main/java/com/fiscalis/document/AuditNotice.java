package com.fiscalis.document;

import com.fiscalis.domain.NoticeSection;
import com.fiscalis.util.Dates;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;

/** Audit notice under Section 177 or 122. Immutable once issued (no update method exists). */
public class AuditNotice extends GeneratedDocument {

    private final String noticeId;
    private final NoticeSection sectionCode;
    private final String reason;
    private final String lineItem;
    private final LocalDate responseDeadline;
    private final String taxpayerName;
    private final String ntn;
    private final int taxYear;
    private final String returnId;
    private String issuedBy;
    private String renderedText;

    public AuditNotice(String noticeId, LocalDateTime issuedDate, NoticeSection sectionCode, String reason,
                       String lineItem, LocalDate responseDeadline, String taxpayerName, String ntn,
                       int taxYear, String returnId) {
        super(noticeId, issuedDate);
        this.noticeId = noticeId;
        this.sectionCode = sectionCode;
        this.reason = reason;
        this.lineItem = lineItem;
        this.responseDeadline = responseDeadline;
        this.taxpayerName = taxpayerName;
        this.ntn = ntn;
        this.taxYear = taxYear;
        this.returnId = returnId;
    }

    /** Set once by DocumentFactory (from the template) or by the DAO when loading. */
    public void setRenderedText(String text) {
        this.renderedText = text;
    }

    public void setIssuedBy(String officerId) {
        this.issuedBy = officerId;
    }

    @Override
    public String render() {
        return renderedText;
    }

    @Override
    protected String pdfTitle() {
        return "Notice under " + sectionCode.label() + " - " + sectionCode.title();
    }

    @Override
    protected LinkedHashMap<String, String> pdfRows() {
        LinkedHashMap<String, String> rows = new LinkedHashMap<>();
        rows.put("Notice ID", noticeId);
        rows.put("Taxpayer", taxpayerName);
        rows.put("NTN", ntn == null ? "-" : ntn);
        rows.put("Tax year", String.valueOf(taxYear));
        rows.put("Issued on", Dates.format(getIssuedDate()));
        rows.put("Respond by", Dates.format(responseDeadline));
        return rows;
    }

    @Override
    protected String pdfBody() {
        return renderedText;
    }

    @Override
    protected String pdfFileName() {
        return noticeId + ".pdf";
    }

    public String getNoticeId() { return noticeId; }
    public NoticeSection getSectionCode() { return sectionCode; }
    public String getReason() { return reason; }
    public String getLineItem() { return lineItem; }
    public LocalDate getResponseDeadline() { return responseDeadline; }
    public String getTaxpayerName() { return taxpayerName; }
    public String getNtn() { return ntn; }
    public int getTaxYear() { return taxYear; }
    public String getReturnId() { return returnId; }
    public String getIssuedBy() { return issuedBy; }
    public String getRenderedText() { return renderedText; }
}
