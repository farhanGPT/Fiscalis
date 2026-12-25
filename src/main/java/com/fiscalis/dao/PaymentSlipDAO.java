package com.fiscalis.dao;

import com.fiscalis.document.CprReceipt;
import com.fiscalis.document.PaymentSlip;

import java.util.List;

/** PSID payment slips and their payment details. */
public interface PaymentSlipDAO {

    List<PaymentSlip> findByReturn(String returnId);

    PaymentSlip findByPsid(String psid);

    boolean existsPsid(String psid);

    void save(PaymentSlip slip);

    /** Marks the slip PAID with its CPR, only if it is still UNPAID. Throws if it was not. */
    void savePayment(PaymentSlip slip, CprReceipt cpr);

    void markPendingReconciliation(String psid);

    /** Deletes an UNPAID slip (UC8 3a: cancel and generate a new one). Paid slips are never deleted. */
    void deleteUnpaid(String psid);
}
