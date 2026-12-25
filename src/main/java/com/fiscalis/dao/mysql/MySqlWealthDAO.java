package com.fiscalis.dao.mysql;

import com.fiscalis.dao.WealthDAO;
import com.fiscalis.domain.Asset;
import com.fiscalis.domain.AssetCategory;
import com.fiscalis.domain.WealthFigures;
import com.fiscalis.domain.WealthStatement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of WealthDAO (wealth_statements + asset_ledger). */
public class MySqlWealthDAO implements WealthDAO {

    private final ConnectionProvider provider;

    public MySqlWealthDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public WealthStatement findStatement(String returnId) {
        try (Connection c = provider.getConnection()) {
            WealthStatement ws = loadStatement(c, returnId);
            if (ws != null) {
                loadAssets(c, ws);
            }
            return ws;
        } catch (SQLException e) {
            throw Jdbc.wrap("Load wealth statement", e);
        }
    }

    private WealthStatement loadStatement(Connection c, String returnId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM wealth_statements WHERE return_id = ?")) {
            ps.setString(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                WealthStatement ws = new WealthStatement(rs.getString("wealth_id"), returnId);
                ws.restore(Jdbc.getMoney(rs, "total_assets_current"), Jdbc.getMoney(rs, "total_assets_previous"),
                        Jdbc.getMoney(rs, "total_liabilities_current"), Jdbc.getMoney(rs, "total_liabilities_previous"),
                        Jdbc.getMoney(rs, "personal_expenses"), Jdbc.getMoney(rs, "reconciled_variance"),
                        rs.getBoolean("is_balanced"), rs.getBoolean("opening_balances_entered"));
                return ws;
            }
        }
    }

    private void loadAssets(Connection c, WealthStatement ws) throws SQLException {
        String sql = "SELECT * FROM asset_ledger WHERE wealth_id = ? ORDER BY acquisition_date, description";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ws.getWealthId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ws.getLedger().restoreAsset(new Asset(rs.getString("asset_id"),
                            AssetCategory.valueOf(rs.getString("asset_category")), rs.getString("description"),
                            Jdbc.getMoney(rs, "purchase_value_historical"), Jdbc.getDate(rs, "acquisition_date")));
                }
            }
        }
    }

    @Override
    public WealthFigures findPreviousClosing(String taxpayerId, int taxYear) {
        String sql = "SELECT w.total_assets_current, w.total_liabilities_current FROM wealth_statements w "
                + "JOIN tax_returns r ON r.return_id = w.return_id WHERE r.user_id = ? AND r.tax_year = ?";
        try (Connection c = provider.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, taxpayerId);
            ps.setInt(2, taxYear - 1);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new WealthFigures(Jdbc.getMoney(rs, "total_assets_current"),
                        Jdbc.getMoney(rs, "total_liabilities_current"));
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load previous closing figures", e);
        }
    }

    @Override
    public void save(WealthStatement ws) {
        Connection c = null;
        try {
            c = provider.getConnection();
            c.setAutoCommit(false);
            upsertStatement(c, ws);
            syncAssets(c, ws);
            c.commit();
        } catch (SQLException e) {
            Jdbc.rollback(c);
            throw Jdbc.wrap("Save wealth statement", e);
        } finally {
            MySqlUserDAO.close(c);
        }
    }

    private void upsertStatement(Connection c, WealthStatement ws) throws SQLException {
        String sql = "INSERT INTO wealth_statements (wealth_id, return_id, total_assets_current, total_assets_previous, "
                + "total_liabilities_current, total_liabilities_previous, personal_expenses, reconciled_variance, "
                + "is_balanced, opening_balances_entered) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) AS n "
                + "ON DUPLICATE KEY UPDATE total_assets_current = n.total_assets_current, "
                + "total_assets_previous = n.total_assets_previous, total_liabilities_current = n.total_liabilities_current, "
                + "total_liabilities_previous = n.total_liabilities_previous, personal_expenses = n.personal_expenses, "
                + "reconciled_variance = n.reconciled_variance, is_balanced = n.is_balanced, "
                + "opening_balances_entered = n.opening_balances_entered";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ws.getWealthId());
            ps.setString(2, ws.getReturnId());
            ps.setBigDecimal(3, ws.getTotalAssetsCurrent());
            ps.setBigDecimal(4, ws.getTotalAssetsPrevious());
            ps.setBigDecimal(5, ws.getTotalLiabilitiesCurrent());
            ps.setBigDecimal(6, ws.getTotalLiabilitiesPrevious());
            ps.setBigDecimal(7, ws.getPersonalExpenses());
            ps.setBigDecimal(8, ws.getReconciledVariance());
            ps.setBoolean(9, ws.isBalanced());
            ps.setBoolean(10, ws.isOpeningBalancesEntered());
            ps.executeUpdate();
        }
    }

    /** Deletes assets that were removed in memory, then upserts the rest. */
    private void syncAssets(Connection c, WealthStatement ws) throws SQLException {
        List<Asset> assets = ws.getLedger().getAssets();
        List<String> keepIds = new ArrayList<>();
        for (Asset a : assets) {
            keepIds.add(a.getAssetId());
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT asset_id FROM asset_ledger WHERE wealth_id = ?")) {
            ps.setString(1, ws.getWealthId());
            try (ResultSet rs = ps.executeQuery();
                 PreparedStatement del = c.prepareStatement("DELETE FROM asset_ledger WHERE asset_id = ?")) {
                while (rs.next()) {
                    String id = rs.getString(1);
                    if (!keepIds.contains(id)) {
                        del.setString(1, id);
                        del.executeUpdate();
                    }
                }
            }
        }
        String upsert = "INSERT INTO asset_ledger (asset_id, wealth_id, asset_category, description, "
                + "purchase_value_historical, acquisition_date) VALUES (?, ?, ?, ?, ?, ?) AS n "
                + "ON DUPLICATE KEY UPDATE purchase_value_historical = n.purchase_value_historical, "
                + "acquisition_date = n.acquisition_date";
        try (PreparedStatement ps = c.prepareStatement(upsert)) {
            for (Asset a : assets) {
                ps.setString(1, a.getAssetId());
                ps.setString(2, ws.getWealthId());
                ps.setString(3, a.getCategory().name());
                ps.setString(4, a.getDescription());
                ps.setBigDecimal(5, a.getPurchaseValueHistorical());
                Jdbc.setDate(ps, 6, a.getAcquisitionDate());
                ps.executeUpdate();
            }
        }
    }
}
