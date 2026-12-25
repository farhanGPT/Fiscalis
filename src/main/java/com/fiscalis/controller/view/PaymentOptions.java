package com.fiscalis.controller.view;

import com.fiscalis.document.CprReceipt;
import com.fiscalis.domain.PaymentMethod;

import java.math.BigDecimal;
import java.util.List;

/** Amount and methods for the Pay Now dialog. existingReceipt is set only for ALREADY_PAID. */
public record PaymentOptions(String psid,
                             BigDecimal amount,
                             List<PaymentMethod> methods,
                             CprReceipt existingReceipt) { }
