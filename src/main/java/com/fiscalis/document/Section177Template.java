package com.fiscalis.document;

import com.fiscalis.util.Dates;

/** Formal wording of a notice under Section 177 (Audit) of the Income Tax Ordinance, 2001. */
public class Section177Template implements NoticeTemplate {

    @Override
    public String format(AuditNotice n) {
        return "Notice under Section 177 - Audit\n\n"
                + "Notice No. " + n.getNoticeId() + "\n"
                + "To: " + n.getTaxpayerName() + " (NTN " + n.getNtn() + ")\n"
                + "Tax Year: " + n.getTaxYear() + "\n\n"
                + "Your income tax return for tax year " + n.getTaxYear() + " has been selected for audit under "
                + "Section 177 of the Income Tax Ordinance, 2001. You are required to produce the records and "
                + "documents supporting the following item(s) of your return and wealth statement:\n\n"
                + "    " + n.getLineItem() + "\n\n"
                + "Reason for selection: " + n.getReason() + "\n\n"
                + "Please submit your explanation together with supporting evidence on or before "
                + Dates.format(n.getResponseDeadline()) + ". Failure to comply may result in the assessment "
                + "being finalised on the basis of the information available.\n\n"
                + "Assistant Commissioner Inland Revenue";
    }
}
