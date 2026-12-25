package com.fiscalis.dao;

import com.fiscalis.domain.WealthFigures;
import com.fiscalis.domain.WealthStatement;

/** Wealth statements (Form 116) with their asset ledger. */
public interface WealthDAO {

    WealthStatement findStatement(String returnId);

    /** Closing assets and liabilities of the statement for taxYear - 1; null if there is none. */
    WealthFigures findPreviousClosing(String taxpayerId, int taxYear);

    /** Upsert of the statement and sync of its assets, in one transaction. */
    void save(WealthStatement statement);
}
