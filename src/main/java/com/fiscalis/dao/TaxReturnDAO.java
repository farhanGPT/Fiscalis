package com.fiscalis.dao;

import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;

import java.math.BigDecimal;
import java.util.List;

/** Tax returns with their income and withholding entries. */
public interface TaxReturnDAO {

    /** The return for that year in ANY state (name kept from the diagram); null if none. */
    TaxReturn findDraft(String taxpayerId, int taxYear);

    TaxReturn findById(String returnId);

    /** Returns in state SUBMITTED, UNDER_AUDIT or NOTICE_ISSUED. */
    List<TaxReturn> findSubmittedReturns(String taxpayerId);

    List<TaxReturn> findReturnsForTaxpayer(String taxpayerId);

    /** Sum of non-deduction income rows; null when the return has no income rows. */
    BigDecimal getDeclaredInflows(String returnId);

    /** Upsert of the return row and replacement of its entries, in one transaction. */
    void save(TaxReturn r);

    /** Return state + submission date + liability and the taxpayer's ATL status, in one transaction. */
    void saveSubmission(TaxReturn r, Taxpayer t);

    /** Display name of the state ("Draft", "Submitted", ...) or null if no return exists. */
    String findReturnState(String taxpayerId, int taxYear);
}
