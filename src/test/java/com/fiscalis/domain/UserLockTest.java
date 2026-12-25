package com.fiscalis.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserLockTest {

    @Test
    void locksAfterFiveFailures() {
        Taxpayer u = new Taxpayer("u", "3520211111111", "Ali", "a@x", "h", 0, null, null, null, null, null, null);
        for (int i = 0; i < 4; i++) {
            u.registerFailedAttempt();
        }
        assertFalse(u.isLocked());
        u.registerFailedAttempt();
        assertTrue(u.isLocked());
        u.resetFailedAttempts();
        assertFalse(u.isLocked());
        assertEquals(0, u.getFailedAttempts());
    }

    @Test
    void sessionEffectiveTaxpayer() {
        Session consultant = new Session("c1", UserRole.CONSULTANT, "Hassan", java.time.LocalDateTime.now());
        assertEquals("c1", consultant.getEffectiveTaxpayerId());
        consultant.switchClient("ali");
        assertEquals("ali", consultant.getEffectiveTaxpayerId());
        consultant.switchClient(null);
        assertEquals("c1", consultant.getEffectiveTaxpayerId());

        Session taxpayer = new Session("t1", UserRole.TAXPAYER, "Ali", java.time.LocalDateTime.now());
        taxpayer.switchClient("other");
        assertEquals("t1", taxpayer.getEffectiveTaxpayerId());
    }
}
