package com.fiscalis.domain;

import java.time.LocalDateTime;

/**
 * Base class of every account.
 * GRASP: Information Expert (knows its role and its own lock-out state).
 */
public abstract class User {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final int LOCK_MINUTES = 15;

    private final String userId;
    private final String cnic;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final UserRole role;
    private int failedAttempts;
    private LocalDateTime lockedUntil;

    protected User(String userId, String cnic, String fullName, String email,
                   String passwordHash, UserRole role, int failedAttempts, LocalDateTime lockedUntil) {
        this.userId = userId;
        this.cnic = cnic;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }

    public boolean hasRole(UserRole r) {
        return role == r;
    }

    public boolean isLocked() {
        return lockedUntil != null && LocalDateTime.now().isBefore(lockedUntil);
    }

    /** Counts a wrong password; the 5th one locks the account for 15 minutes. */
    public void registerFailedAttempt() {
        if (lockedUntil != null && !isLocked()) {
            failedAttempts = 0;     // an old lock has run out: start counting again
            lockedUntil = null;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            lockedUntil = LocalDateTime.now().plusMinutes(LOCK_MINUTES);
        }
    }

    public void resetFailedAttempts() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    /** Which screen the UI opens after login. */
    public abstract String getDashboardName();

    public String getUserId() { return userId; }
    public String getCnic() { return cnic; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public UserRole getRole() { return role; }
    public int getFailedAttempts() { return failedAttempts; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
}
