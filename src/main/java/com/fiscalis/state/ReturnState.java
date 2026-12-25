package com.fiscalis.state;

import com.fiscalis.domain.TaxReturn;

/**
 * Lifecycle state of a tax return.
 * Pattern: State (state interface). GRASP: Low Coupling, Information Expert (isEditable).
 * Each concrete state allows only its own legal transition and creates the next state.
 */
public interface ReturnState {

    String getName();

    boolean isEditable();

    void submit(TaxReturn r);

    void flagForAudit(TaxReturn r);

    void issueNotice(TaxReturn r);
}
