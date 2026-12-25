package com.fiscalis.document;

import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.PaymentStatus;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.util.Dates;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Creates every document and its number (PSID, CPR, notice id), and picks the notice template.
 * Pattern: Factory. GRASP: Creator, Pure Fabrication.
 */
public class DocumentFactory {

    public static final int SLIP_VALID_DAYS = 15;
    private final SecureRandom random = new SecureRandom();

    /** PSID = "10" + 15 random digits: always 17 digits and never starts with zero. */
    public PaymentSlip createPaymentSlip(TaxReturn r) {
        String psid = "10" + randomDigits(15);
        return new PaymentSlip(UUID.randomUUID().toString(), Dates.now(), psid, r.getNetPayable(),
                Dates.today().plusDays(SLIP_VALID_DAYS), r.getReturnId(), r.getOwnerNtn(), r.getTaxYear(),
                PaymentStatus.UNPAID);
    }

    /** Receipt for a slip that has just been marked paid. */
    public CprReceipt createCprReceipt(PaymentSlip s) {
        String cpr = "CPR" + randomDigits(12);
        s.recordReceipt(cpr);
        return new CprReceipt(cpr, s.getAmountDue(), s.getPaymentDate(), s.getPsidNumber(), s.getNtn(),
                s.getTaxYear(), s.getPaymentMethod(), s.getGatewayReference());
    }

    /** Builds the notice and renders its text with the template for the chosen section. */
    public AuditNotice createAuditNotice(TaxReturn r, NoticeSection s, String lineItems, String reason,
                                         LocalDate deadline) {
        String noticeId = "NTC-" + s.number() + "-" + r.getTaxYear() + "-" + randomDigits(6);
        AuditNotice notice = new AuditNotice(noticeId, Dates.now(), s, reason.trim(), lineItems.trim(), deadline,
                r.getOwnerName(), r.getOwnerNtn(), r.getTaxYear(), r.getReturnId());
        NoticeTemplate template = templateFor(s);
        notice.setRenderedText(template.format(notice));
        return notice;
    }

    /** Rebuilds a receipt for an already paid slip (to show or print it again). */
    public CprReceipt receiptFor(PaymentSlip paid) {
        return new CprReceipt(paid.getCprNumber(), paid.getAmountDue(), paid.getPaymentDate(), paid.getPsidNumber(),
                paid.getNtn(), paid.getTaxYear(), paid.getPaymentMethod(), paid.getGatewayReference());
    }

    private NoticeTemplate templateFor(NoticeSection s) {
        switch (s) {
            case SECTION_177:
                return new Section177Template();
            case SECTION_122:
                return new Section122Template();
            default:
                throw new IllegalArgumentException("Unknown section " + s);
        }
    }

    private String randomDigits(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
