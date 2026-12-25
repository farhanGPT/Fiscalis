package com.fiscalis.document;

import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.payment.GatewayResponse;
import com.fiscalis.payment.MockPaymentGateway;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.fiscalis.TestConfigs.pkr;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentFactoryTest {

    private final DocumentFactory factory = new DocumentFactory();

    private TaxReturn submittedReturn() {
        TaxReturn r = new TaxReturn("r1", "t1", 2026, TaxpayerCategory.IT_FREELANCE_EXPORT);
        r.restoreOwner("Noor Fatima", "2345672-5");
        return r;
    }

    @Test
    void psidShape() {
        for (int i = 0; i < 50; i++) {
            PaymentSlip slip = factory.createPaymentSlip(submittedReturn());
            assertTrue(slip.getPsidNumber().matches("\\d{17}"));
            assertNotEquals('0', slip.getPsidNumber().charAt(0));
            assertFalse(slip.isPaid());
            assertEquals(LocalDate.now().plusDays(15), slip.getDueDate());
        }
    }

    @Test
    void cprShapeAndPdf() {
        PaymentSlip slip = factory.createPaymentSlip(submittedReturn());
        slip.markPaid(LocalDateTime.now());
        slip.recordPaymentDetails(PaymentMethod.ONLINE_BANKING, "GW1234567890");
        CprReceipt cpr = factory.createCprReceipt(slip);
        assertTrue(cpr.getCprNumber().matches("CPR\\d{12}"));
        assertEquals(cpr.getCprNumber(), slip.getCprNumber());
        byte[] pdf = cpr.exportPdf().getBytes();
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void noticeTemplatesDiffer() {
        AuditNotice n177 = factory.createAuditNotice(submittedReturn(), NoticeSection.SECTION_177,
                "Wealth statement - bank balance", "Unexplained increase", LocalDate.now().plusDays(14));
        AuditNotice n122 = factory.createAuditNotice(submittedReturn(), NoticeSection.SECTION_122,
                "Export receipts", "Mismatch", LocalDate.now().plusDays(14));
        assertTrue(n177.getNoticeId().matches("NTC-177-2026-\\d{6}"));
        assertTrue(n122.getNoticeId().matches("NTC-122-2026-\\d{6}"));
        assertTrue(n177.render().contains("Section 177"));
        assertTrue(n122.render().contains("Section 122"));
        assertTrue(n177.render().contains("Noor Fatima"));
        assertEquals("%PDF", new String(n122.exportPdf().getBytes(), 0, 4));
    }

    @Test
    void mockGatewayDeclinesLargeAtm() {
        MockPaymentGateway gw = new MockPaymentGateway(0);
        GatewayResponse declined = gw.pay("1", pkr("500001"), PaymentMethod.ATM);
        assertFalse(declined.success());
        GatewayResponse ok = gw.pay("1", pkr("500001"), PaymentMethod.ONLINE_BANKING);
        assertTrue(ok.success());
        assertTrue(ok.reference().matches("GW\\d{10}"));
    }
}
