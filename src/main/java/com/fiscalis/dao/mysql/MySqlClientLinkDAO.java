package com.fiscalis.dao.mysql;

import com.fiscalis.dao.ClientLinkDAO;
import com.fiscalis.domain.ConsultantClient;
import com.fiscalis.domain.Taxpayer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of ClientLinkDAO. */
public class MySqlClientLinkDAO implements ClientLinkDAO {

    private final ConnectionProvider provider;

    public MySqlClientLinkDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public List<Taxpayer> findClients(String consultantId) {
        String sql = "SELECT u.user_id, u.cnic, u.full_name, u.email, u.password_hash, u.user_role, "
                + "u.failed_attempts, u.locked_until, t.ntn, t.category, t.atl_status, t.address, t.mobile, "
                + "NULL AS firm_name, NULL AS officer_code, NULL AS designation "
                + "FROM consultant_clients cc JOIN users u ON u.user_id = cc.client_id "
                + "JOIN taxpayers t ON t.user_id = u.user_id WHERE cc.consultant_id = ? ORDER BY u.full_name";
        List<Taxpayer> clients = new ArrayList<>();
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, consultantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    clients.add((Taxpayer) MySqlUserDAO.map(rs));
                }
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load clients", e);
        }
        return clients;
    }

    @Override
    public boolean isLinked(String consultantId, String clientId) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM consultant_clients WHERE consultant_id = ? AND client_id = ?")) {
            ps.setString(1, consultantId);
            ps.setString(2, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Check client link", e);
        }
    }

    @Override
    public void save(ConsultantClient link) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO consultant_clients (consultant_id, client_id, linked_at) VALUES (?, ?, ?)")) {
            ps.setString(1, link.getConsultantId());
            ps.setString(2, link.getClientId());
            Jdbc.setDateTime(ps, 3, link.getLinkedAt());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Save client link", e);
        }
    }

    @Override
    public void delete(String consultantId, String clientId) {
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM consultant_clients WHERE consultant_id = ? AND client_id = ?")) {
            ps.setString(1, consultantId);
            ps.setString(2, clientId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Jdbc.wrap("Remove client link", e);
        }
    }
}
