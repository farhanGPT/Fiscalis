package com.fiscalis.payment;

import com.fiscalis.domain.PaymentMethod;

import java.math.BigDecimal;

/**
 * Bank / payment network. GRASP: Low Coupling (a real gateway can replace the mock without
 * touching PaymentController).
 */
public interface PaymentGateway {

    GatewayResponse pay(String psid, BigDecimal amount, PaymentMethod method);
}
