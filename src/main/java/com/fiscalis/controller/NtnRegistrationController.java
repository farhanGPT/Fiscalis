package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.dao.DuplicateKeyException;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.util.Result;

import java.util.List;

/** UC2 Register NTN. GRASP: Controller. Follows Deliverable 5, Sequence Diagram UC2. */
public class NtnRegistrationController extends BaseController {

    private static final int MAX_NTN_ATTEMPTS = 5;
    private Taxpayer taxpayer;

    public NtnRegistrationController(AppContext ctx) {
        super(ctx);
    }

    public Result<Taxpayer> selectRegisterNtn() {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            taxpayer = ctx.getUserDAO().findTaxpayerById(effectiveTaxpayerId());
            if (taxpayer == null) {
                return Result.fail("NOT_FOUND", "Taxpayer profile not found");
            }
            return Result.ok(taxpayer);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<String> submitRegistration(TaxpayerCategory category, String address, String mobile) {
        if (taxpayer == null) {
            Result<Taxpayer> loaded = selectRegisterNtn();
            if (!loaded.isOk()) {
                return loaded.asFailure();
            }
        }
        List<String> errors = ctx.getIdentityValidator().validateRegistration(category, address, mobile);
        if (!errors.isEmpty()) {
            return Result.fail("INVALID_FIELDS", errors);
        }
        if (taxpayer.hasNtn()) {
            return Result.failWithValue("NTN_EXISTS", taxpayer.getNtn(), "NTN already exists: " + taxpayer.getNtn());
        }
        String cleanMobile = ctx.getIdentityValidator().normalizeMobile(mobile);
        // A generated NTN may (rarely) already exist: try again with a new number.
        for (int attempt = 1; attempt <= MAX_NTN_ATTEMPTS; attempt++) {
            String ntn = ctx.getFbrService().generateNtn(taxpayer.getCnic());
            taxpayer.assignNtn(ntn, category);
            taxpayer.updateContact(address.trim(), cleanMobile);
            try {
                ctx.getUserDAO().save(taxpayer);
                logAction("REGISTER_NTN");
                return Result.ok(ntn);
            } catch (DuplicateKeyException e) {
                System.err.println("Generated NTN already taken, retrying");
            } catch (DataAccessException e) {
                taxpayer.assignNtn(null, null);
                return saveFailed(e, "Could not save. Retry?");
            }
        }
        taxpayer.assignNtn(null, null);
        return Result.fail("SAVE_FAILED", "Could not save. Retry?");
    }
}
