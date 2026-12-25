package com.fiscalis.state;

import com.fiscalis.domain.TaxReturn;

/** Pattern: State (concrete state). Final state: a notice was issued, no further transitions. */
public class NoticeIssuedState implements ReturnState {

    @Override
    public String getName() { return "Notice Issued"; }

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
        throw new InvalidStateTransitionException(getName(), "issue a notice");
    }
}
