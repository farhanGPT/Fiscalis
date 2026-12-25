package com.fiscalis.dao;

import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.User;

import java.time.LocalDateTime;

/** Users and their role tables. GRASP: Pure Fabrication, Low Coupling (controllers see only this interface). */
public interface UserDAO {

    User findByCnic(String normalizedCnic);

    User findById(String userId);

    Taxpayer findTaxpayerById(String userId);

    /** Accepts an NTN ("1234567-8") or a CNIC (with or without dashes). */
    Taxpayer findTaxpayerByCnicOrNtn(String key);

    /** Inserts or updates users + the role table. Throws DuplicateKeyException on a duplicate NTN. */
    void save(User user);

    void recordLogin(String userId, LocalDateTime at);

    void logAction(String userId, String actingForId, String action);

    boolean existsNtn(String ntn);
}
