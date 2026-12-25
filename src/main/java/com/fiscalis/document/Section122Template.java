package com.fiscalis.document;

import com.fiscalis.util.Dates;

/** Formal wording of a notice under Section 122 (Amendment of Assessment). */
public class Section122Template implements NoticeTemplate {

    @Override
    public String format(AuditNotice n) {
        return "Notice under Section 122 - Amendment of Assessment\n\n"
                + "Notice No. " + n.getNoticeId() + "\n"
                + "To: " + n.getTaxpayerName() + " (NTN " + n.getNtn() + ")\n"
                + "Tax Year: " + n.getTaxYear() + "\n\n"
                + "On the basis of definite information available with this office, it is proposed to amend "
                + "your deemed assessment for tax year " + n.getTaxYear() + " under Section 122 of the Income Tax "
                + "Ordinance, 2001, in respect of the following item(s):\n\n"
                + "    " + n.getLineItem() + "\n\n"
                + "Grounds: " + n.getReason() + "\n\n"
                + "You are given an opportunity to show cause why the assessment should not be amended. Your "
                + "written reply must reach this office on or before " + Dates.format(n.getResponseDeadline())
                + ", failing which the amended assessment order will be passed without further notice.\n\n"
                + "Assistant Commissioner Inland Revenue";
    }
}
