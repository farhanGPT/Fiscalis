package com.fiscalis.domain;

import java.time.LocalDateTime;

/** A tax consultant who files on behalf of linked clients. */
public class TaxConsultant extends User {

    private final String firmName;

    public TaxConsultant(String userId, String cnic, String fullName, String email, String passwordHash,
                         int failedAttempts, LocalDateTime lockedUntil, String firmName) {
        super(userId, cnic, fullName, email, passwordHash, UserRole.CONSULTANT, failedAttempts, lockedUntil);
        this.firmName = firmName;
    }

    @Override
    public String getDashboardName() {
        return "CONSULTANT_DASHBOARD";
    }

    public String getFirmName() { return firmName; }
}
