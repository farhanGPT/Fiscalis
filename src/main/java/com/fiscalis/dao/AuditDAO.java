package com.fiscalis.dao;

import com.fiscalis.document.AuditNotice;
import com.fiscalis.domain.AuditLog;
import com.fiscalis.domain.TaxReturn;

import java.util.List;

/** Audit flags and notices. There is deliberately no method to update or delete either. */
public interface AuditDAO {

    /** Return state + audit_log insert, in one transaction. */
    void saveFlag(TaxReturn r, AuditLog log);

    /** Notice insert + return state, in one transaction. */
    void saveNotice(AuditNotice n, TaxReturn r);

    List<AuditNotice> findNoticesForTaxpayer(String taxpayerId);

    List<AuditNotice> findNoticesIssuedBy(String officerId);

    AuditNotice findNotice(String noticeId);

    List<AuditLog> findLogForReturn(String returnId);
}
