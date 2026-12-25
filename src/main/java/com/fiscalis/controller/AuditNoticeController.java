package com.fiscalis.controller;

import com.fiscalis.app.AppContext;
import com.fiscalis.controller.view.NoticeForm;
import com.fiscalis.dao.DataAccessException;
import com.fiscalis.document.AuditNotice;
import com.fiscalis.document.PdfFile;
import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.UserRole;
import com.fiscalis.state.InvalidStateTransitionException;
import com.fiscalis.state.ReturnState;
import com.fiscalis.util.Dates;
import com.fiscalis.util.Result;

import java.time.LocalDate;
import java.util.List;

/**
 * UC12 Issue Audit Notice (Section 177 / 122). GRASP: Controller.
 * The DocumentFactory picks the template; notice insert + state change are one transaction.
 * An issued notice is immutable. Follows Deliverable 5, Sequence Diagram UC12.
 */
public class AuditNoticeController extends BaseController {

    private TaxReturn taxReturn;
    private NoticeSection section;
    private AuditNotice preview;

    public AuditNoticeController(AppContext ctx) {
        super(ctx);
    }

    public Result<NoticeForm> issueNotice(String returnId, NoticeSection chosenSection) {
        Result<Void> access = requireRole(UserRole.FBR_OFFICER);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            TaxReturn r = ctx.getTaxReturnDAO().findById(returnId);
            if (r == null) {
                return Result.fail("NOT_FOUND", "Return not found");
            }
            if (!r.getStateName().equals("Under Audit")) {
                return Result.fail("WRONG_STATE", "A notice needs a return Under Audit; this one is " + r.getStateName());
            }
            this.taxReturn = r;
            this.section = chosenSection;
            this.preview = null;
            return Result.ok(new NoticeForm(r.getReturnId(), r.getOwnerName(), r.getOwnerNtn(), r.getTaxYear(), chosenSection));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    public Result<AuditNotice> submitNoticeDetails(String lineItems, String reason, LocalDate responseDeadline) {
        if (taxReturn == null) {
            return Result.fail("NOT_FOUND", "Choose the return and section first");
        }
        if (lineItems == null || lineItems.isBlank()) {
            return Result.fail("INVALID_FIELDS", "lineItems: Enter the line item(s) under query");
        }
        if (reason == null || reason.isBlank()) {
            return Result.fail("INVALID_FIELDS", "reason: Enter the reason");
        }
        if (responseDeadline == null || !responseDeadline.isAfter(Dates.today())) {
            return Result.fail("INVALID_FIELDS", "deadline: The response deadline must be after today");
        }
        try {
            preview = ctx.getDocumentFactory().createAuditNotice(taxReturn, section, lineItems, reason, responseDeadline);
            preview.setIssuedBy(session.getUserId());
            return Result.ok(preview);
        } catch (RuntimeException e) {
            preview = null;
            return Result.fail("DOC_FAILED", "Could not prepare the notice. Please retry.");
        }
    }

    public Result<AuditNotice> confirmIssue(boolean confirmed) {
        if (preview == null) {
            return Result.fail("NOT_FOUND", "Prepare the notice first");
        }
        if (!confirmed) {
            preview = null;
            return Result.fail("CANCELLED", "No notice issued. The return stays Under Audit.");
        }
        ReturnState before = taxReturn.getState();
        try {
            taxReturn.issueNotice(preview);        // UnderAuditState creates NoticeIssuedState
        } catch (InvalidStateTransitionException e) {
            return Result.fail("WRONG_STATE", "Cannot issue: return is " + e.getCurrentStateName());
        }
        try {
            ctx.getAuditDAO().saveNotice(preview, taxReturn);
        } catch (DataAccessException e) {
            taxReturn.setState(before);
            return saveFailed(e, "Could not issue the notice. Please retry.");
        }
        AuditNotice issued = preview;
        preview = null;
        return Result.ok(issued);
    }

    /** For the officer, or for the taxpayer the notice was sent to (also a consultant acting for them). */
    public Result<PdfFile> exportNotice(String noticeId) {
        if (session == null) {
            return Result.fail("FORBIDDEN", "Please sign in first");
        }
        try {
            AuditNotice n = ctx.getAuditDAO().findNotice(noticeId);
            if (n == null) {
                return Result.fail("NOT_FOUND", "Notice not found");
            }
            boolean officer = session.getRole() == UserRole.FBR_OFFICER;
            if (!officer && !ownsReturn(ctx.getTaxReturnDAO().findById(n.getReturnId()))) {
                return Result.fail("FORBIDDEN", "This notice was not issued to you");
            }
            return Result.ok(n.exportPdf());
        } catch (DataAccessException e) {
            return dbError(e);
        } catch (RuntimeException e) {
            return Result.fail("DOC_FAILED", "Could not create the PDF. Please retry.");
        }
    }

    /** S8 "View Audit Notices" for the taxpayer (or consultant with the client open). */
    public Result<List<AuditNotice>> listNoticesForTaxpayer() {
        Result<Void> access = requireTaxpayerWork();
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            return Result.ok(ctx.getAuditDAO().findNoticesForTaxpayer(effectiveTaxpayerId()));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }

    /** S12: notices issued by the signed-in officer. */
    public Result<List<AuditNotice>> listNoticesIssued() {
        Result<Void> access = requireRole(UserRole.FBR_OFFICER);
        if (!access.isOk()) {
            return access.asFailure();
        }
        try {
            return Result.ok(ctx.getAuditDAO().findNoticesIssuedBy(session.getUserId()));
        } catch (DataAccessException e) {
            return dbError(e);
        }
    }
}
