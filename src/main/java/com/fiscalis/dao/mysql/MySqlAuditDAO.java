package com.fiscalis.dao.mysql;

import com.fiscalis.dao.AuditDAO;
import com.fiscalis.document.AuditNotice;
import com.fiscalis.domain.AuditLog;
import com.fiscalis.domain.NoticeSection;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.state.ReturnStates;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of AuditDAO. Audit rows and notices are insert-only. */
public class MySqlAuditDAO implements AuditDAO {

    private static final String SELECT_NOTICE =
            "SELECT n.*, r.tax_year, u.full_name, t.ntn FROM audit_notices n "
            + "JOIN tax_returns r ON r.return_id = n.return_id JOIN users u ON u.user_id = r.user_id "
            + "JOIN taxpayers t ON t.user_id = r.user_id ";

    private final ConnectionProvider provider;

    public MySqlAuditDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public void saveFlag(TaxReturn r, AuditLog log) {
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            updateState(c, r);
            String sql = "INSERT INTO audit_log (log_id, return_id, officer_id, reason, line_item, logged_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, log.getLogId());
                ps.setString(2, log.getReturnId());
                ps.setString(3, log.getOfficerId());
                ps.setString(4, log.getReason());
                Jdbc.setString(ps, 5, log.getLineItem());
                Jdbc.setDateTime(ps, 6, log.getLoggedAt());
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save audit flag", e);
        } finally {
            MySqlUserDAO.close(c);
        }
    }

    @Override
    public void saveNotice(AuditNotice n, TaxReturn r) {
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            String sql = "INSERT INTO audit_notices (notice_id, return_id, section_code, notice_reason, line_item, "
                    + "response_deadline, issued_date, issued_by, notice_text) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, n.getNoticeId());
                ps.setString(2, n.getReturnId());
                ps.setString(3, n.getSectionCode().name());
                ps.setString(4, n.getReason());
                ps.setString(5, n.getLineItem());
                Jdbc.setDate(ps, 6, n.getResponseDeadline());
                Jdbc.setDateTime(ps, 7, n.getIssuedDate());
                ps.setString(8, n.getIssuedBy());
                ps.setString(9, n.getRenderedText());
                ps.executeUpdate();
            }
            updateState(c, r);
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save audit notice", e);
        } finally {
            MySqlUserDAO.close(c);
        }
    }

    private void updateState(Connection c, TaxReturn r) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE tax_returns SET current_state = ? WHERE return_id = ?")) {
            ps.setString(1, ReturnStates.toCode(r.getState()));
            ps.setString(2, r.getReturnId());
            ps.executeUpdate();
        }
    }

    @Override
    public List<AuditNotice> findNoticesForTaxpayer(String taxpayerId) {
        return queryNotices(SELECT_NOTICE + "WHERE r.user_id = ? ORDER BY n.issued_date DESC", taxpayerId);
    }

    @Override
    public List<AuditNotice> findNoticesIssuedBy(String officerId) {
        return queryNotices(SELECT_NOTICE + "WHERE n.issued_by = ? ORDER BY n.issued_date DESC", officerId);
    }

    @Override
    public AuditNotice findNotice(String noticeId) {
        List<AuditNotice> list = queryNotices(SELECT_NOTICE + "WHERE n.notice_id = ?", noticeId);
        return list.isEmpty() ? null : list.get(0);
    }

    private List<AuditNotice> queryNotices(String sql, String param) {
        List<AuditNotice> notices = new ArrayList<>();
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditNotice n = new AuditNotice(rs.getString("notice_id"), Jdbc.getDateTime(rs, "issued_date"),
                            NoticeSection.valueOf(rs.getString("section_code")), rs.getString("notice_reason"),
                            rs.getString("line_item"), Jdbc.getDate(rs, "response_deadline"),
                            rs.getString("full_name"), rs.getString("ntn"), rs.getInt("tax_year"),
                            rs.getString("return_id"));
                    n.setIssuedBy(rs.getString("issued_by"));
                    n.setRenderedText(rs.getString("notice_text"));
                    notices.add(n);
                }
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load audit notices", e);
        }
        return notices;
    }

    @Override
    public List<AuditLog> findLogForReturn(String returnId) {
        List<AuditLog> logs = new ArrayList<>();
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM audit_log WHERE return_id = ? ORDER BY logged_at DESC")) {
            ps.setString(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new AuditLog(rs.getString("log_id"), rs.getString("return_id"),
                            rs.getString("officer_id"), rs.getString("reason"), rs.getString("line_item"),
                            Jdbc.getDateTime(rs, "logged_at")));
                }
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load audit log", e);
        }
        return logs;
    }
}
