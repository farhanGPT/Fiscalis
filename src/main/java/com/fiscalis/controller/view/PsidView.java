package com.fiscalis.controller.view;

import com.fiscalis.document.PaymentSlip;

import java.math.BigDecimal;
import java.util.List;

/** Selected return on the PSID screen with its existing slips. */
public record PsidView(String returnId,
                       int taxYear,
                       String stateName,
                       BigDecimal netPayable,
                       List<PaymentSlip> existingSlips) { }
