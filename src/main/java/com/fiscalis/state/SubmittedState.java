package com.fiscalis.state;

import com.fiscalis.domain.TaxReturn;

/** Pattern: State (concrete state). Locked for editing; an officer may flag it for audit. */
public class SubmittedState implements ReturnState {

    @Override
    public String getName() { return "Submitted"; }

    @Override
    public boolean isEditable() { return false; }

    @Override
    public void submit(TaxReturn r) {
        throw new InvalidStateTransitionException(getName(), "submit");
    }

    @Override
    public void flagForAudit(TaxReturn r) {
        r.setState(new UnderAuditState());
    }

    @Override
    public void issueNotice(TaxReturn r) {
        throw new InvalidStateTransitionException(getName(), "issue a notice");
    }
}
