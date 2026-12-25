package com.fiscalis.document;

/** Wording of a notice. GRASP: Low Coupling (the factory only knows this interface). */
public interface NoticeTemplate {

    String format(AuditNotice n);
}
