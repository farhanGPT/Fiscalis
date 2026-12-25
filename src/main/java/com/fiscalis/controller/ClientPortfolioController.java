package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.ClientRow;
import com.fiscalis.controller.view.MaskedClient;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.domain.ConsultantClient;
import com.fiscalis.domain.Session;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.UserRole;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;

import java.util.ArrayList;
import java.util.List;

/**
 * UC10 Manage Client Portfolio. GRASP: Controller, Creator (creates ConsultantClient).
 * A consultant only ever sees clients linked to them. Follows Deliverable 5, Sequence Diagram UC10.
 */
public class ClientPortfolioController extends BaseController {

    private Taxpayer pendingClient;

    public ClientPortfolioController(AppContext ctx) {
        super(ctx);
    }

    public Result<List<ClientRow>> openClients() {
        Result<Void> access = requireRole(UserRole.CONSULTANT);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            List<ClientRow> rows = new ArrayList<>();
            int year = ctx.getSelectedTaxYear();
            for (Taxpayer t : ctx.getClientLinkDAO().findClients(session.getUserId())) {
                String state = ctx.getTaxReturnDAO().findReturnState(t.getUserId(), year);
                rows.add(new ClientRow(t.getUserId(), t.getFullName(), maskCnic(t.getCnic()), t.getNtn(),
                        t.getAtlStatus(), state == null ? "Not started" : state));
            }
            return Result.ok(rows);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<MaskedClient> addClient(String cnicOrNtn) {
        Result<Void> access = requireRole(UserRole.CONSULTANT);
        if (!access.isOk()) {
            return access.asFailure();
        }
        pendingClient = null;
        try {
            Taxpayer t = ctx.getUserDAO().findTaxpayerByCnicOrNtn(cnicOrNtn);
            if (t == null) {
                return Result.fail("NOT_FOUND", "No taxpayer found with that CNIC or NTN");
            }
            if (ctx.getClientLinkDAO().isLinked(session.getUserId(), t.getUserId())) {
                return Result.fail("ALREADY_LINKED", t.getFullName() + " is already your client");
            }
            pendingClient = t;
            return Result.ok(new MaskedClient(t.getUserId(), t.getFullName(), maskCnic(t.getCnic()), t.getNtn()));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<ConsultantClient> confirmClient(boolean authorised) {
        if (pendingClient == null) {
            return Result.fail("NOT_FOUND", "Find the taxpayer first");
        }
        if (!authorised) {
            pendingClient = null;
            return Result.fail("CANCELLED", "Confirm that you are authorised to act for this taxpayer");
        }
        ConsultantClient link = new ConsultantClient(session.getUserId(), pendingClient.getUserId(), Dates.now());
        try {
            ctx.getClientLinkDAO().save(link);
            logger.log(session.getUserId(), pendingClient.getUserId(), "ADD_CLIENT");
            pendingClient = null;
            return Result.ok(link);
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not add the client. Please retry.");
        }
    }

    public Result<Session> openClient(String clientId) {
        Result<Void> access = requireRole(UserRole.CONSULTANT);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            if (!ctx.getClientLinkDAO().isLinked(session.getUserId(), clientId)) {
                return Result.fail("NOT_LINKED", "This taxpayer is not your client");
            }
            Taxpayer client = ctx.getUserDAO().findTaxpayerById(clientId);
            session.switchClient(clientId, client.getFullName());
            logger.log(session.getUserId(), clientId, "OPEN_CLIENT");
            return Result.ok(session);
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** Removes only the link; the client's account and returns stay. */
    public Result<Void> removeClient(String clientId, boolean confirmed) {
        Result<Void> access = requireRole(UserRole.CONSULTANT);
        if (!access.isOk()) {
            return access;
        }
        if (!confirmed) {
            return Result.fail("CANCELLED", "Client not removed");
        }
        try {
            if (!ctx.getClientLinkDAO().isLinked(session.getUserId(), clientId)) {
                return Result.fail("NOT_LINKED", "This taxpayer is not your client");
            }
            ctx.getClientLinkDAO().delete(session.getUserId(), clientId);
            if (clientId.equals(session.getActingClientId())) {
                session.switchClient(null);
            }
            logger.log(session.getUserId(), clientId, "REMOVE_CLIENT");
            return Result.ok(null);
        } catch (DataAccessException e) {
            return saveFailed(e, "Could not remove the client. Please retry.");
        }
    }

    /** UC10 7a: warn before removing a client who has Draft or Submitted returns. */
    public boolean clientHasOpenReturns(String clientId) {
        try {
            for (TaxReturn r : ctx.getTaxReturnDAO().findReturnsForTaxpayer(clientId)) {
                String state = r.getStateName();
                if (state.equals("Draft") || state.equals("Submitted")) {
                    return true;
                }
            }
            return false;
        } catch (DataAccessException e) {
            return false;
        }
    }

    public void exitClient() {
        if (session != null) {
            session.switchClient(null);
        }
    }

    /** "3520211111111" -> "35202-*****11-1": enough to recognise, not enough to misuse. */
    public static String maskCnic(String cnic) {
        if (cnic == null || cnic.length() != 13) {
            return cnic;
        }
        return cnic.substring(0, 5) + "-*****" + cnic.substring(10, 12) + "-" + cnic.substring(12);
    }
}
