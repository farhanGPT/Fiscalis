package com.fiscalis.domain;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A taxpayer account.
 * GRASP: Creator (startReturn creates the TaxReturn it owns), Information Expert (NTN and ATL status).
 */
public class Taxpayer extends User {

    private String ntn;
    private TaxpayerCategory category;
    private AtlStatus atlStatus;
    private String address;
    private String mobile;

    public Taxpayer(String userId, String cnic, String fullName, String email, String passwordHash,
                    int failedAttempts, LocalDateTime lockedUntil,
                    String ntn, TaxpayerCategory category, AtlStatus atlStatus, String address, String mobile) {
        super(userId, cnic, fullName, email, passwordHash, UserRole.TAXPAYER, failedAttempts, lockedUntil);
        this.ntn = ntn;
        this.category = category;
        this.atlStatus = atlStatus == null ? AtlStatus.NON_FILER : atlStatus;
        this.address = address;
        this.mobile = mobile;
    }

    public boolean hasNtn() {
        return ntn != null && !ntn.isBlank();
    }

    /** A newly registered taxpayer starts as a non-filer until the first return is submitted. */
    public void assignNtn(String newNtn, TaxpayerCategory newCategory) {
        this.ntn = newNtn;
        this.category = newCategory;
        this.atlStatus = AtlStatus.NON_FILER;
    }

    public void updateContact(String newAddress, String newMobile) {
        this.address = newAddress;
        this.mobile = newMobile;
    }

    /** Creator: the taxpayer creates its own return for a tax year. */
    public TaxReturn startReturn(int taxYear) {
        return new TaxReturn(UUID.randomUUID().toString(), getUserId(), taxYear, category);
    }

    /** A return that is no longer editable has been submitted, so the taxpayer is on the ATL. */
    public void updateAtlStatus(TaxReturn submitted) {
        if (!submitted.isEditable()) {
            atlStatus = AtlStatus.FILER;
        }
    }

    /** Used only to undo updateAtlStatus when the submission transaction fails. */
    public void restoreAtlStatus(AtlStatus status) {
        this.atlStatus = status;
    }

    public boolean isFiler() {
        return atlStatus == AtlStatus.FILER;
    }

    @Override
    public String getDashboardName() {
        return "TAXPAYER_DASHBOARD";
    }

    public String getNtn() { return ntn; }
    public TaxpayerCategory getCategory() { return category; }
    public AtlStatus getAtlStatus() { return atlStatus; }
    public String getAddress() { return address; }
    public String getMobile() { return mobile; }
}
