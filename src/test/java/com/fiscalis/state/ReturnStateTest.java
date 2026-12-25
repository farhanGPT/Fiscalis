package com.fiscalis.state;

import com.fiscalis.document.AuditNotice;
import com.fiscalis.domain.AuditLog;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.TaxpayerCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReturnStateTest {

    private TaxReturn newReturn() {
        return new TaxReturn("r1", "t1", 2027, TaxpayerCategory.SALARIED);
    }

    @Test
    void legalChain() {
        TaxReturn r = newReturn();
        assertEquals("Draft", r.getStateName());
        assertTrue(r.isEditable());

        r.submit();
        assertEquals("Submitted", r.getStateName());
        assertFalse(r.isEditable());
        assertNotNull(r.getSubmissionDate());

        AuditLog log = r.flagForAudit("officer", "Unexplained increase", "Bank balance");
        assertEquals("Under Audit", r.getStateName());
        assertEquals("r1", log.getReturnId());

        r.issueNotice((AuditNotice) null);
        assertEquals("Notice Issued", r.getStateName());
    }

    @Test
    void draftCannotBeFlaggedOrNoticed() {
        TaxReturn r = newReturn();
        assertThrows(InvalidStateTransitionException.class, () -> r.flagForAudit("o", "x", "y"));
        assertThrows(InvalidStateTransitionException.class, () -> r.issueNotice((AuditNotice) null));
    }

    @Test
    void submittedCannotBeSubmittedAgainOrNoticed() {
        TaxReturn r = newReturn();
        r.submit();
        assertThrows(InvalidStateTransitionException.class, r::submit);
        assertThrows(InvalidStateTransitionException.class, () -> r.issueNotice((AuditNotice) null));
    }

    @Test
    void underAuditCannotBeFlaggedAgain() {
        TaxReturn r = newReturn();
        r.submit();
        r.flagForAudit("o", "x", "y");
        InvalidStateTransitionException e =
                assertThrows(InvalidStateTransitionException.class, () -> r.flagForAudit("o", "x", "y"));
        assertEquals("Under Audit", e.getCurrentStateName());
        assertThrows(InvalidStateTransitionException.class, r::submit);
    }

    @Test
    void noticeIssuedIsFinal() {
        TaxReturn r = newReturn();
        r.submit();
        r.flagForAudit("o", "x", "y");
        r.issueNotice((AuditNotice) null);
        assertThrows(InvalidStateTransitionException.class, r::submit);
        assertThrows(InvalidStateTransitionException.class, () -> r.flagForAudit("o", "x", "y"));
        assertThrows(InvalidStateTransitionException.class, () -> r.issueNotice((AuditNotice) null));
    }

    @Test
    void lockedReturnRejectsEdits() {
        TaxReturn r = newReturn();
        r.submit();
        assertThrows(IllegalStateException.class, () -> r.addIncome("SALARY_BASIC", java.math.BigDecimal.TEN));
    }

    @Test
    void codesRoundTrip() {
        assertEquals("UNDER_AUDIT", ReturnStates.toCode(new UnderAuditState()));
        assertEquals("NOTICE_ISSUED", ReturnStates.toCode(new NoticeIssuedState()));
        assertEquals("Submitted", ReturnStates.fromCode("SUBMITTED").getName());
        assertEquals("Draft", ReturnStates.fromCode(ReturnStates.toCode(new DraftState())).getName());
    }
}
