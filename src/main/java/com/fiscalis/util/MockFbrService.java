package com.fiscalis.util;

import java.security.SecureRandom;

/**
 * Stands in for FBR's NTN issuing service. GRASP: Pure Fabrication.
 * NTN = 7 random digits + a check digit (sum of the digits mod 10), formatted "NNNNNNN-C".
 */
public class MockFbrService {

    private final SecureRandom random = new SecureRandom();

    public String generateNtn(String cnic) {
        StringBuilder digits = new StringBuilder();
        digits.append(1 + random.nextInt(9));      // no leading zero
        for (int i = 1; i < 7; i++) {
            digits.append(random.nextInt(10));
        }
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += digits.charAt(i) - '0';
        }
        return digits + "-" + (sum % 10);
    }
}
