package com.fiscalis.util;

import com.fiscalis.domain.TaxpayerCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentityValidatorTest {

    private final IdentityValidator v = new IdentityValidator();

    @Test
    void cnic() {
        assertTrue(v.validateCnic("35202-1111111-1"));
        assertTrue(v.validateCnic("3520211111111"));
        assertFalse(v.validateCnic("35202-111111-1"));
        assertFalse(v.validateCnic("352021111111"));
        assertFalse(v.validateCnic("35202111111112"));
        assertFalse(v.validateCnic("abcde-1111111-1"));
        assertFalse(v.validateCnic(null));
        assertEquals("3520211111111", v.normalizeCnic("35202-1111111-1"));
    }

    @Test
    void ntnAndMobile() {
        assertTrue(v.validateNtn("1234561-3"));
        assertFalse(v.validateNtn("123456-3"));
        assertTrue(v.validateMobile("03001234567"));
        assertTrue(v.validateMobile("0300-1234567"));
        assertTrue(v.validateMobile("+923001234567"));
        assertFalse(v.validateMobile("123"));
    }

    @Test
    void registration() {
        assertEquals(3, v.validateRegistration(null, "abc", "123").size());
        assertTrue(v.validateRegistration(TaxpayerCategory.BUSINESS, "House 1, Lahore", "03001234567").isEmpty());
    }

    @Test
    void generatedNtnIsValid() {
        MockFbrService fbr = new MockFbrService();
        for (int i = 0; i < 20; i++) {
            String ntn = fbr.generateNtn("3520211111111");
            assertTrue(v.validateNtn(ntn), ntn);
            int sum = 0;
            for (int k = 0; k < 7; k++) {
                sum += ntn.charAt(k) - '0';
            }
            assertEquals(sum % 10, ntn.charAt(8) - '0');
        }
    }

    @Test
    void passwordHasher() {
        PasswordHasher h = new PasswordHasher();
        String stored = h.hash("Fiscalis@123");
        assertTrue(h.matches("Fiscalis@123", stored));
        assertFalse(h.matches("wrong", stored));
    }

    @Test
    void moneyFormatting() {
        assertEquals("1,234,567", Money.format(Money.of(1234567)));
        assertEquals("+PKR 500,000", Money.formatSignedPkr(Money.of(500000)));
        assertEquals("PKR 0", Money.formatSignedPkr(Money.ZERO));
        assertEquals(0, Money.of(1234567).compareTo(Money.parse("1,234,567")));
    }
}
