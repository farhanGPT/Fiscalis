package com.fiscalis.domain;

import java.time.LocalDateTime;

/** An FBR officer who reviews submitted returns and issues audit notices. */
public class FbrOfficer extends User {

    private final String officerCode;
    private final String designation;

    public FbrOfficer(String userId, String cnic, String fullName, String email, String passwordHash,
                      int failedAttempts, LocalDateTime lockedUntil, String officerCode, String designation) {
        super(userId, cnic, fullName, email, passwordHash, UserRole.FBR_OFFICER, failedAttempts, lockedUntil);
        this.officerCode = officerCode;
        this.designation = designation;
    }

    @Override
    public String getDashboardName() {
        return "OFFICER_AUDIT_CENTER";
    }

    public String getOfficerCode() { return officerCode; }
    public String getDesignation() { return designation; }
}
