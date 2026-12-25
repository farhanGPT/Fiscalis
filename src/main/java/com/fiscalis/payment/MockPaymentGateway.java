package com.fiscalis.payment;

import com.fiscalis.domain.PaymentMethod;

import java.math.BigDecimal;
import java.security.SecureRandom;

/**
 * Simulated bank. Takes about 800 ms; ATM payments above 500,000 are declined (daily limit).
 * GRASP: Pure Fabrication.
 */
public class MockPaymentGateway implements PaymentGateway {

    public static final BigDecimal ATM_LIMIT = new BigDecimal("500000");
    private final long delayMillis;
    private final SecureRandom random = new SecureRandom();

    public MockPaymentGateway() {
        this(800);
    }

    public MockPaymentGateway(long delayMillis) {
        this.delayMillis = delayMillis;
    }

    @Override
    public GatewayResponse pay(String psid, BigDecimal amount, PaymentMethod method) {
        pause();
        if (method == PaymentMethod.ATM && amount.compareTo(ATM_LIMIT) > 0) {
            return new GatewayResponse(false, null, "ATM daily limit exceeded");
        }
        StringBuilder ref = new StringBuilder("GW");
        for (int i = 0; i < 10; i++) {
            ref.append(random.nextInt(10));
        }
        return new GatewayResponse(true, ref.toString(), null);
    }

    private void pause() {
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
