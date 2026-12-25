package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.dao.DuplicateKeyException;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.TaxConsultant;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.User;
import com.fiscalis.domain.UserRole;
import com.fiscalis.util.Dates;
import com.fiscalis.util.IdentityValidator;
import com.fiscalis.util.Result;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Account sign-up (Taxpayer or Tax Consultant). GRASP: Controller, Creator (creates the User and its Session).
 * A new taxpayer starts with no NTN: the NTN is issued later through UC2 (Register NTN).
 * FBR officers are never self-registered.
 */
public class SignUpController extends BaseController {

    public SignUpController(AppContext ctx) {
        super(ctx);
    }

    /**
     * Creates the account and signs the new user in. Failure codes: INVALID_FIELDS (errors are
     * "field: message" with field = name, cnic, email, firm, password, confirm), CNIC_EXISTS, DB_ERROR.
     */
    public Result<Session> signUp(UserRole role, String fullName, String cnic, String email,
                                  String firmName, String password, String confirm) {
        if (role != UserRole.TAXPAYER && role != UserRole.CONSULTANT) {
            return Result.fail("FORBIDDEN", "Only taxpayers and consultants can create an account");
        }
        IdentityValidator v = ctx.getIdentityValidator();
        List<String> errors = new ArrayList<>();
        if (!v.validateFullName(fullName)) {
            errors.add("name: Enter your full name (letters only)");
        }
        if (!v.validateCnic(cnic)) {
            errors.add("cnic: CNIC must be 13 digits, e.g. 35202-1234567-1");
        }
        if (!v.validateEmail(email)) {
            errors.add("email: Enter a valid e-mail address");
        }
        if (role == UserRole.CONSULTANT && (firmName == null || firmName.trim().length() < 2)) {
            errors.add("firm: Enter your firm name");
        }
        if (!v.validatePassword(password)) {
            errors.add("password: At least 8 characters, with a letter and a digit");
        } else if (!password.equals(confirm)) {
            errors.add("confirm: Passwords do not match");
        }
        if (!errors.isEmpty()) {
            return Result.fail("INVALID_FIELDS", errors);
        }

        String normalized = v.normalizeCnic(cnic);
        try {
            // Checked first: the save below is an upsert and must never overwrite an existing account.
            if (ctx.getUserDAO().findByCnic(normalized) != null) {
                return Result.fail("CNIC_EXISTS", "An account with this CNIC already exists. Please sign in.");
            }
            String id = UUID.randomUUID().toString();
            String hash = ctx.getPasswordHasher().hash(password);
            User user;
            if (role == UserRole.TAXPAYER) {
                user = new Taxpayer(id, normalized, fullName.trim(), email.trim(), hash, 0, null,
                        null, null, AtlStatus.NON_FILER, null, null);
            } else {
                user = new TaxConsultant(id, normalized, fullName.trim(), email.trim(), hash, 0, null,
                        firmName.trim());
            }
            ctx.getUserDAO().save(user);

            LocalDateTime now = Dates.now();
            Session s = new Session(user.getUserId(), user.getRole(), user.getFullName(), now);
            ctx.getUserDAO().recordLogin(user.getUserId(), now);
            ctx.setCurrentSession(s);
            return Result.ok(s);
        } catch (DuplicateKeyException e) {
            return Result.fail("CNIC_EXISTS", "An account with this CNIC already exists. Please sign in.");
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }
}
