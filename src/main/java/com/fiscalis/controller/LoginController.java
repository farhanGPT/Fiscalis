package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.User;
import com.fiscalis.domain.UserRole;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;

import java.time.LocalDateTime;

/**
 * UC1 Login (role-based access). GRASP: Controller, Creator (creates the Session).
 * Message order follows Deliverable 5, Sequence Diagram UC1.
 */
public class LoginController extends BaseController {

    private UserRole selectedRole;

    public LoginController(AppContext ctx) {
        super(ctx);
    }

    public void selectRole(UserRole role) {
        this.selectedRole = role;
    }

    public Result<Session> login(String cnic, String password) {
        if (selectedRole == null) {
            return Result.fail("INVALID_FIELDS", "Choose how you want to sign in");
        }
        if (!ctx.getIdentityValidator().validateCnic(cnic)) {
            return Result.fail("INVALID_CNIC", "CNIC must be 13 digits, e.g. 35202-1234567-1");
        }
        String normalized = ctx.getIdentityValidator().normalizeCnic(cnic);
        try {
            User user = ctx.getUserDAO().findByCnic(normalized);
            if (user == null) {
                return Result.fail("INVALID_LOGIN", "Invalid CNIC or password");
            }
            if (user.isLocked()) {
                return Result.fail("ACCOUNT_LOCKED", "Account locked for 15 minutes");
            }
            if (!ctx.getPasswordHasher().matches(password, user.getPasswordHash())) {
                user.registerFailedAttempt();
                ctx.getUserDAO().save(user);
                if (user.isLocked()) {
                    return Result.fail("ACCOUNT_LOCKED", "Account locked for 15 minutes");
                }
                return Result.fail("INVALID_LOGIN", "Invalid CNIC or password");
            }
            if (!user.hasRole(selectedRole)) {
                return Result.fail("ROLE_MISMATCH", "This account is not registered as " + selectedRole.label());
            }
            user.resetFailedAttempts();
            ctx.getUserDAO().save(user);
            LocalDateTime now = Dates.now();
            Session session = new Session(user.getUserId(), user.getRole(), user.getFullName(), now);
            ctx.getUserDAO().recordLogin(user.getUserId(), now);
            ctx.setCurrentSession(session);
            return Result.ok(session);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public UserRole getSelectedRole() {
        return selectedRole;
    }
}
