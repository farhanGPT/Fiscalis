package com.fiscalis.dao.mysql;

import com.fiscalis.dao.TaxReturnDAO;
import com.fiscalis.domain.IncomeEntry;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.domain.WithholdingEntry;
import com.fiscalis.state.ReturnStates;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of TaxReturnDAO. Rebuilds the right state object through ReturnStates. */
public class MySqlTaxReturnDAO implements TaxReturnDAO {

    private static final String SELECT_RETURN =
            "SELECT r.*, u.full_name, t.ntn FROM tax_returns r "
            + "JOIN users u ON u.user_id = r.user_id JOIN taxpayers t ON t.user_id = r.user_id ";

    private final ConnectionProvider provider;

    public MySqlTaxReturnDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public TaxReturn findDraft(String taxpayerId, int taxYear) {
        List<TaxReturn> list = query(SELECT_RETURN + "WHERE r.user_id = ? AND r.tax_year = ?", taxpayerId, taxYear);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public TaxReturn findById(String returnId) {
        List<TaxReturn> list = query(SELECT_RETURN + "WHERE r.return_id = ?", returnId, null);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<TaxReturn> findSubmittedReturns(String taxpayerId) {
        return query(SELECT_RETURN + "WHERE r.user_id = ? AND r.current_state <> 'DRAFT' ORDER BY r.tax_year DESC",
                taxpayerId, null);
    }

    @Override
    public List<TaxReturn> findReturnsForTaxpayer(String taxpayerId) {
        return query(SELECT_RETURN + "WHERE r.user_id = ? ORDER BY r.tax_year DESC", taxpayerId, null);
    }

    /** Runs a return query with one string parameter and an optional int parameter. */
    private List<TaxReturn> query(String sql, String param, Integer year) {
        List<TaxReturn> returns = new ArrayList<>();
        List<String> storedStates = new ArrayList<>();
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            if (year != null) {
                ps.setInt(2, year);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    returns.add(mapRow(rs));
                    storedStates.add(rs.getString("current_state"));
                }
            }
            // entries first, state last: a locked return refuses new entries
            for (int i = 0; i < returns.size(); i++) {
                loadEntries(c, returns.get(i));
                returns.get(i).setState(ReturnStates.fromCode(storedStates.get(i)));
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load tax return", e);
        }
        return returns;
    }

    private TaxReturn mapRow(ResultSet rs) throws SQLException {
        TaxReturn r = new TaxReturn(rs.getString("return_id"), rs.getString("user_id"), rs.getInt("tax_year"),
                TaxpayerCategory.valueOf(rs.getString("income_source_type")));
        r.restoreTaxCredits(Jdbc.getMoney(rs, "tax_credits"));
        r.restoreLiability(Jdbc.getMoney(rs, "calculated_tax_liability"));
        r.restoreSubmissionDate(Jdbc.getDateTime(rs, "submission_date"));
        r.restoreFilerAtSubmission(Jdbc.getBoolean(rs, "filer_at_submission"));
        r.restoreOwner(rs.getString("full_name"), rs.getString("ntn"));
        return r;
    }

    private void loadEntries(Connection c, TaxReturn r) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT income_type, amount FROM income_entries WHERE return_id = ? ORDER BY entry_id")) {
            ps.setString(1, r.getReturnId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.addIncome(rs.getString("income_type"), Jdbc.getMoney(rs, "amount"));
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT type, amount FROM withholding_entries WHERE return_id = ? ORDER BY entry_id")) {
            ps.setString(1, r.getReturnId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.addWithholding(rs.getString("type"), Jdbc.getMoney(rs, "amount"));
                }
            }
        }
    }

    @Override
    public BigDecimal getDeclaredInflows(String returnId) {
        String sql = "SELECT COUNT(*) AS n, SUM(amount) AS total FROM income_entries "
                + "WHERE return_id = ? AND income_type NOT LIKE 'DEDUCTION\\_%'";
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt("n") == 0) {
                    return null;
                }
                return Jdbc.getMoney(rs, "total");
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load declared inflows", e);
        }
    }

    @Override
    public void save(TaxReturn r) {
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            upsertReturn(c, r);
            replaceEntries(c, r);
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save tax return", e);
        } finally {
            MySqlUserDAO.close(c);
        }
    }

    private void upsertReturn(Connection c, TaxReturn r) throws SQLException {
        String sql = "INSERT INTO tax_returns (return_id, user_id, tax_year, income_source_type, gross_income, "
                + "withholding_tax_paid, tax_credits, calculated_tax_liability, current_state, submission_date, "
                + "filer_at_submission) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) AS n "
                + "ON DUPLICATE KEY UPDATE income_source_type = n.income_source_type, gross_income = n.gross_income, "
                + "withholding_tax_paid = n.withholding_tax_paid, tax_credits = n.tax_credits, "
                + "calculated_tax_liability = n.calculated_tax_liability, current_state = n.current_state, "
                + "submission_date = n.submission_date, filer_at_submission = n.filer_at_submission";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, r.getReturnId());
            ps.setString(2, r.getTaxpayerId());
            ps.setInt(3, r.getTaxYear());
            ps.setString(4, r.getIncomeSourceType().name());
            ps.setBigDecimal(5, r.getGrossIncome());
            ps.setBigDecimal(6, r.getWithholdingTaxPaid());
            ps.setBigDecimal(7, r.getTaxCredits());
            ps.setBigDecimal(8, r.getCalculatedTaxLiability() == null ? BigDecimal.ZERO : r.getCalculatedTaxLiability());
            ps.setString(9, ReturnStates.toCode(r.getState()));
            Jdbc.setDateTime(ps, 10, r.getSubmissionDate());
            Jdbc.setBoolean(ps, 11, r.getFilerAtSubmission());
            ps.executeUpdate();
        }
    }

    private void replaceEntries(Connection c, TaxReturn r) throws SQLException {
        try (PreparedStatement del = c.prepareStatement("DELETE FROM income_entries WHERE return_id = ?")) {
            del.setString(1, r.getReturnId());
            del.executeUpdate();
        }
        try (PreparedStatement del = c.prepareStatement("DELETE FROM withholding_entries WHERE return_id = ?")) {
            del.setString(1, r.getReturnId());
            del.executeUpdate();
        }
        try (PreparedStatement ins = c.prepareStatement(
                "INSERT INTO income_entries (return_id, income_type, description, amount) VALUES (?, ?, ?, ?)")) {
            for (IncomeEntry e : r.getIncomeEntries()) {
                ins.setString(1, r.getReturnId());
                ins.setString(2, e.getIncomeType());
                ins.setString(3, e.getDescription());
                ins.setBigDecimal(4, e.getAmount());
                ins.executeUpdate();
            }
        }
        try (PreparedStatement ins = c.prepareStatement(
                "INSERT INTO withholding_entries (return_id, type, amount) VALUES (?, ?, ?)")) {
            for (WithholdingEntry e : r.getWithholdingEntries()) {
                ins.setString(1, r.getReturnId());
                ins.setString(2, e.getType());
                ins.setBigDecimal(3, e.getAmount());
                ins.executeUpdate();
            }
        }
    }

    @Override
    public void saveSubmission(TaxReturn r, Taxpayer t) {
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            upsertReturn(c, r);
            replaceEntries(c, r);
            try (PreparedStatement ps = c.prepareStatement("UPDATE taxpayers SET atl_status = ? WHERE user_id = ?")) {
                ps.setString(1, t.getAtlStatus().name());
                ps.setString(2, t.getUserId());
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save submission", e);
        } finally {
            MySqlUserDAO.close(c);
        }
    }

    @Override
    public String findReturnState(String taxpayerId, int taxYear) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT current_state FROM tax_returns WHERE user_id = ? AND tax_year = ?")) {
            ps.setString(1, taxpayerId);
            ps.setInt(2, taxYear);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? ReturnStates.displayName(rs.getString(1)) : null;
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load return state", e);
        }
    }
}
