package com.fiscalis.dao.mysql;

import com.fiscalis.dao.UserDAO;
import com.fiscalis.domain.AtlStatus;
import com.fiscalis.domain.FbrOfficer;
import com.fiscalis.domain.TaxConsultant;
import com.fiscalis.domain.Taxpayer;
import com.fiscalis.domain.TaxpayerCategory;
import com.fiscalis.domain.User;
import com.fiscalis.domain.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** MySQL implementation of UserDAO. GRASP: Pure Fabrication. */
public class MySqlUserDAO implements UserDAO {

    private static final String SELECT_USER =
            "SELECT u.user_id, u.cnic, u.full_name, u.email, u.password_hash, u.user_role, u.failed_attempts, "
            + "u.locked_until, t.ntn, t.category, t.atl_status, t.address, t.mobile, c.firm_name, "
            + "o.officer_code, o.designation "
            + "FROM users u "
            + "LEFT JOIN taxpayers t ON t.user_id = u.user_id "
            + "LEFT JOIN consultants c ON c.user_id = u.user_id "
            + "LEFT JOIN fbr_officers o ON o.user_id = u.user_id ";

    private final ConnectionProvider provider;

    public MySqlUserDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public User findByCnic(String normalizedCnic) {
        return findOne(SELECT_USER + "WHERE u.cnic = ?", normalizedCnic);
    }

    @Override
    public User findById(String userId) {
        return findOne(SELECT_USER + "WHERE u.user_id = ?", userId);
    }

    @Override
    public Taxpayer findTaxpayerById(String userId) {
        User u = findById(userId);
        return u instanceof Taxpayer ? (Taxpayer) u : null;
    }

    @Override
    public Taxpayer findTaxpayerByCnicOrNtn(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String k = key.trim();
        User u;
        if (k.matches("\\d{7}-\\d")) {
            u = findOne(SELECT_USER + "WHERE t.ntn = ?", k);
        } else {
            u = findOne(SELECT_USER + "WHERE u.cnic = ?", k.replaceAll("[^0-9]", ""));
        }
        return u instanceof Taxpayer ? (Taxpayer) u : null;
    }

    private User findOne(String sql, String param) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Find user", e);
        }
    }

    /** Builds the right subclass from the role column. */
    static User map(ResultSet rs) throws SQLException {
        String id = rs.getString("user_id");
        String cnic = rs.getString("cnic");
        String name = rs.getString("full_name");
        String email = rs.getString("email");
        String hash = rs.getString("password_hash");
        int failed = rs.getInt("failed_attempts");
        LocalDateTime locked = Jdbc.getDateTime(rs, "locked_until");
        UserRole role = UserRole.valueOf(rs.getString("user_role"));
        switch (role) {
            case TAXPAYER:
                return mapTaxpayer(rs, id, cnic, name, email, hash, failed, locked);
            case CONSULTANT:
                return new TaxConsultant(id, cnic, name, email, hash, failed, locked, rs.getString("firm_name"));
            default:
                return new FbrOfficer(id, cnic, name, email, hash, failed, locked,
                        rs.getString("officer_code"), rs.getString("designation"));
        }
    }

    private static Taxpayer mapTaxpayer(ResultSet rs, String id, String cnic, String name, String email,
                                        String hash, int failed, LocalDateTime locked) throws SQLException {
        String category = rs.getString("category");
        String atl = rs.getString("atl_status");
        return new Taxpayer(id, cnic, name, email, hash, failed, locked, rs.getString("ntn"),
                category == null ? null : TaxpayerCategory.valueOf(category),
                atl == null ? AtlStatus.NON_FILER : AtlStatus.valueOf(atl),
                rs.getString("address"), rs.getString("mobile"));
    }

    @Override
    public void save(User user) {
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            upsertUser(c, user);
            switch (user.getRole()) {
                case TAXPAYER:
                    upsertTaxpayer(c, (Taxpayer) user);
                    break;
                case CONSULTANT:
                    upsertConsultant(c, (TaxConsultant) user);
                    break;
                default:
                    upsertOfficer(c, (FbrOfficer) user);
                    break;
            }
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save user", e);
        } finally {
            close(c);
        }
    }

    private void upsertUser(Connection c, User u) throws SQLException {
        String sql = "INSERT INTO users (user_id, cnic, full_name, email, password_hash, user_role, failed_attempts, "
                + "locked_until) VALUES (?, ?, ?, ?, ?, ?, ?, ?) AS n "
                + "ON DUPLICATE KEY UPDATE full_name = n.full_name, email = n.email, password_hash = n.password_hash, "
                + "failed_attempts = n.failed_attempts, locked_until = n.locked_until";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUserId());
            ps.setString(2, u.getCnic());
            ps.setString(3, u.getFullName());
            ps.setString(4, u.getEmail());
            ps.setString(5, u.getPasswordHash());
            ps.setString(6, u.getRole().name());
            ps.setInt(7, u.getFailedAttempts());
            Jdbc.setDateTime(ps, 8, u.getLockedUntil());
            ps.executeUpdate();
        }
    }

    private void upsertTaxpayer(Connection c, Taxpayer t) throws SQLException {
        String sql = "INSERT INTO taxpayers (user_id, ntn, category, atl_status, address, mobile) "
                + "VALUES (?, ?, ?, ?, ?, ?) AS n ON DUPLICATE KEY UPDATE ntn = n.ntn, category = n.category, "
                + "atl_status = n.atl_status, address = n.address, mobile = n.mobile";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getUserId());
            Jdbc.setString(ps, 2, t.getNtn());
            Jdbc.setString(ps, 3, t.getCategory() == null ? null : t.getCategory().name());
            ps.setString(4, t.getAtlStatus().name());
            Jdbc.setString(ps, 5, t.getAddress());
            Jdbc.setString(ps, 6, t.getMobile());
            ps.executeUpdate();
        }
    }

    private void upsertConsultant(Connection c, TaxConsultant t) throws SQLException {
        String sql = "INSERT INTO consultants (user_id, firm_name) VALUES (?, ?) AS n "
                + "ON DUPLICATE KEY UPDATE firm_name = n.firm_name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getUserId());
            ps.setString(2, t.getFirmName());
            ps.executeUpdate();
        }
    }

    private void upsertOfficer(Connection c, FbrOfficer o) throws SQLException {
        String sql = "INSERT INTO fbr_officers (user_id, officer_code, designation) VALUES (?, ?, ?) AS n "
                + "ON DUPLICATE KEY UPDATE officer_code = n.officer_code, designation = n.designation";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, o.getUserId());
            ps.setString(2, o.getOfficerCode());
            ps.setString(3, o.getDesignation());
            ps.executeUpdate();
        }
    }

    @Override
    public void recordLogin(String userId, LocalDateTime at) {
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET last_login = ? WHERE user_id = ?")) {
            Jdbc.setDateTime(ps, 1, at);
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Record login", e);
        }
    }

    @Override
    public void logAction(String userId, String actingForId, String action) {
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO action_log (user_id, acting_for_id, action) VALUES (?, ?, ?)")) {
            ps.setString(1, userId);
            Jdbc.setString(ps, 2, actingForId);
            ps.setString(3, action);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Log action", e);
        }
    }

    @Override
    public boolean existsNtn(String ntn) {
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM taxpayers WHERE ntn = ?")) {
            ps.setString(1, ntn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Check NTN", e);
        }
    }

    static void close(Connection c) {
        if (c != null) {
            try {
                c.close();
            } catch (SQLException ignored) {
                // nothing useful to do
            }
        }
    }
}
