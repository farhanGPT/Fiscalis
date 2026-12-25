package com.fiscalis.state;

import com.fiscalis.domain.TaxReturn;

/** Pattern: State (concrete state). The only editable state; can only be submitted. */
public class DraftState implements ReturnState {

    @Override
    public String getName() { return "Draft"; }

    @Override
    public boolean isEditable() { return true; }

    @Override
    public void submit(TaxReturn r) {
        r.setState(new SubmittedState());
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
