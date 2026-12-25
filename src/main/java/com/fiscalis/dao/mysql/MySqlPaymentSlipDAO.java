package com.fiscalis.dao.mysql;

import com.fiscalis.dao.DataAccessException;
import com.fiscalis.dao.PaymentSlipDAO;
import com.fiscalis.document.CprReceipt;
import com.fiscalis.document.PaymentSlip;
import com.fiscalis.domain.PaymentMethod;
import com.fiscalis.domain.PaymentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of PaymentSlipDAO. */
public class MySqlPaymentSlipDAO implements PaymentSlipDAO {

    private static final String SELECT_SLIP =
            "SELECT s.*, r.tax_year, t.ntn FROM payment_slips s "
            + "JOIN tax_returns r ON r.return_id = s.return_id JOIN taxpayers t ON t.user_id = r.user_id ";

    private final ConnectionProvider provider;

    public MySqlPaymentSlipDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public List<PaymentSlip> findByReturn(String returnId) {
        List<PaymentSlip> slips = new ArrayList<>();
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_SLIP + "WHERE s.return_id = ? ORDER BY s.issued_date DESC")) {
            ps.setString(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    slips.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load payment slips", e);
        }
        return slips;
    }

    @Override
    public PaymentSlip findByPsid(String psid) {
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_SLIP + "WHERE s.psid_number = ?")) {
            ps.setString(1, psid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load payment slip", e);
        }
    }

    private PaymentSlip map(ResultSet rs) throws SQLException {
        PaymentSlip slip = new PaymentSlip(rs.getString("slip_id"), Jdbc.getDateTime(rs, "issued_date"),
                rs.getString("psid_number"), Jdbc.getMoney(rs, "amount_due"), Jdbc.getDate(rs, "due_date"),
                rs.getString("return_id"), rs.getString("ntn"), rs.getInt("tax_year"),
                PaymentStatus.valueOf(rs.getString("payment_status")));
        String method = rs.getString("payment_method");
        slip.restorePayment(slip.getPaymentStatus(), Jdbc.getDateTime(rs, "payment_date"),
                method == null ? null : PaymentMethod.valueOf(method), rs.getString("gateway_reference"),
                rs.getString("cpr_number"));
        return slip;
    }

    @Override
    public boolean existsPsid(String psid) {
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM payment_slips WHERE psid_number = ?")) {
            ps.setString(1, psid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Check PSID", e);
        }
    }

    @Override
    public void save(PaymentSlip slip) {
        String sql = "INSERT INTO payment_slips (slip_id, return_id, psid_number, amount_due, due_date, "
                + "payment_status, issued_date) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, slip.getDocumentId());
            ps.setString(2, slip.getReturnId());
            ps.setString(3, slip.getPsidNumber());
            ps.setBigDecimal(4, slip.getAmountDue());
            Jdbc.setDate(ps, 5, slip.getDueDate());
            ps.setString(6, slip.getPaymentStatus().name());
            Jdbc.setDateTime(ps, 7, slip.getIssuedDate());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Save payment slip", e);
        }
    }

    /** The WHERE payment_status = 'UNPAID' makes paying the same PSID twice impossible. */
    @Override
    public void savePayment(PaymentSlip slip, CprReceipt cpr) {
        String sql = "UPDATE payment_slips SET payment_status = 'PAID', payment_date = ?, payment_method = ?, "
                + "gateway_reference = ?, cpr_number = ? WHERE psid_number = ? AND payment_status = 'UNPAID'";
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            int updated;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                Jdbc.setDateTime(ps, 1, slip.getPaymentDate());
                ps.setString(2, slip.getPaymentMethod().name());
                ps.setString(3, slip.getGatewayReference());
                ps.setString(4, cpr.getCprNumber());
                ps.setString(5, slip.getPsidNumber());
                updated = ps.executeUpdate();
            }
            if (updated != 1) {
                throw new DataAccessException("Slip " + slip.getPsidNumber() + " is no longer unpaid");
            }
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save payment", e);
        } catch (DataAccessException e) {
            Jdbc.rollback(c);
            throw e;
        } finally {
            MySqlUserDAO.close(c);
        }
    }

    @Override
    public void markPendingReconciliation(String psid) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "UPDATE payment_slips SET payment_status = 'PENDING_RECONCILIATION' "
                + "WHERE psid_number = ? AND payment_status = 'UNPAID'")) {
            ps.setString(1, psid);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Mark pending reconciliation", e);
        }
    }

    @Override
    public void deleteUnpaid(String psid) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM payment_slips WHERE psid_number = ? AND payment_status = 'UNPAID'")) {
            ps.setString(1, psid);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Cancel payment slip", e);
        }
    }
}
