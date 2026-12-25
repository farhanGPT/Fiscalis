package com.fiscalis.state;

import com.fiscalis.domain.TaxReturn;

/** Pattern: State (concrete state). Flagged by an officer; a notice may now be issued. */
public class UnderAuditState implements ReturnState {

    @Override
    public String getName() { return "Under Audit"; }

    @Override
    public boolean isEditable() { return false; }

    @Override
    public void submit(TaxReturn r) {
        throw new InvalidStateTransitionException(getName(), "submit");
    }

    @Override
    public void flagForAudit(TaxReturn r) {
        throw new InvalidStateTransitionException(getName(), "flag for audit");
    }

    @Override
    public void issueNotice(TaxReturn r) {
        r.setState(new NoticeIssuedState());
    }
}
