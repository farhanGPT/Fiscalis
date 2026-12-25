package com.fiscalis.util;

import com.fiscalis.domain.TaxpayerCategory;

import java.util.ArrayList;
import java.util.List;

/** Checks CNIC, NTN and registration fields. GRASP: High Cohesion, Pure Fabrication. */
public class IdentityValidator {

    /** 13 digits, either plain or as 5-7-1 with dashes. */
    public boolean validateCnic(String cnic) {
        if (cnic == null) {
            return false;
        }
        String c = cnic.trim();
        return c.matches("\\d{13}") || c.matches("\\d{5}-\\d{7}-\\d");
    }

    /** Digits only, so "35202-1111111-1" and "3520211111111" are the same CNIC. */
    public String normalizeCnic(String cnic) {
        return cnic == null ? "" : cnic.replaceAll("[^0-9]", "");
    }

    /** "1234567-8": 7 digits, a dash, 1 check digit. */
    public boolean validateNtn(String ntn) {
        return ntn != null && ntn.trim().matches("\\d{7}-\\d");
    }

    /** Pakistani mobile: 03XXXXXXXXX or +923XXXXXXXXX (spaces and dashes ignored). */
    public boolean validateMobile(String mobile) {
        if (mobile == null) {
            return false;
        }
        String m = mobile.replace("-", "").replace(" ", "");
        return m.matches("03\\d{9}") || m.matches("\\+923\\d{9}");
    }

    public String normalizeMobile(String mobile) {
        return mobile == null ? null : mobile.replace("-", "").replace(" ", "");
    }

    /** Each error starts with the field name so the UI can put it under the right field. */
    public List<String> validateRegistration(TaxpayerCategory c, String address, String mobile) {
        List<String> errors = new ArrayList<>();
        if (c == null) {
            errors.add("category: Choose a taxpayer category");
        }
        if (address == null || address.trim().length() < 5) {
            errors.add("address: Address must be at least 5 characters");
        }
        if (!validateMobile(mobile)) {
            errors.add("mobile: Enter a Pakistani mobile number like 03001234567");
        }
        return errors;
    }

    // ---------------------------------------------------------------- sign-up fields

    /** Simple e-mail shape check: something@something.something */
    public boolean validateEmail(String email) {
        return email != null && email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    /** Letters, spaces, dots, apostrophes and hyphens, 3 to 100 characters. */
    public boolean validateFullName(String name) {
        return name != null && name.trim().matches("[\\p{L} .'\\-]{3,100}");
    }

    /** At least 8 characters with one letter and one digit. */
    public boolean validatePassword(String password) {
        return password != null && password.length() >= 8
                && password.matches(".*[A-Za-z].*") && password.matches(".*\\d.*");
    }
}
