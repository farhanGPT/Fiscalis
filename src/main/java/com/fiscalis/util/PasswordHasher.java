package com.fiscalis.util;

import org.mindrot.jbcrypt.BCrypt;

/** BCrypt hashing (cost 10). Passwords are never stored or logged in plain text. GRASP: High Cohesion. */
public class PasswordHasher {

    private static final int COST = 10;

    public String hash(String raw) {
        return BCrypt.hashpw(raw, BCrypt.gensalt(COST));
    }

    public boolean matches(String raw, String stored) {
        if (raw == null || stored == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(raw, stored);
        } catch (IllegalArgumentException e) {
            return false;   // stored value is not a valid BCrypt hash
        }
    }
}
