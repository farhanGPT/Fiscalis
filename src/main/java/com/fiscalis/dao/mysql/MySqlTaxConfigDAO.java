package com.fiscalis.dao.mysql;

import com.fiscalis.dao.TaxConfigDAO;
import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.tax.TaxSlab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of TaxConfigDAO (tax_rate_config + tax_slabs). */
public class MySqlTaxConfigDAO implements TaxConfigDAO {

    private final ConnectionProvider provider;

    public MySqlTaxConfigDAO(ConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public TaxRateConfig getConfig(int taxYear) {
        try (Connection c = provider.getConnection()) {
            TaxRateConfig cfg = loadConfigRow(c, taxYear);
            if (cfg != null) {
                loadSlabs(c, cfg);
            }
            return cfg;
        } catch (SQLException e) {
            throw Jdbc.wrap("Load tax config", e);
        }
    }

    private TaxRateConfig loadConfigRow(Connection c, int taxYear) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM tax_rate_config WHERE tax_year = ?")) {
            ps.setInt(1, taxYear);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new TaxRateConfig(taxYear, rs.getBigDecimal("export_rate"),
                        Jdbc.getMoney(rs, "surcharge_threshold"), rs.getBigDecimal("surcharge_rate_salaried"),
                        rs.getBigDecimal("surcharge_rate_non_salaried"), rs.getBigDecimal("non_filer_surcharge_rate"),
                        Jdbc.getMoney(rs, "late_penalty_per_day"), rs.getBigDecimal("late_penalty_cap_percent"),
                        Jdbc.getMoney(rs, "late_penalty_minimum"), Jdbc.getDate(rs, "filing_deadline"));
            }
        }
    }

    private void loadSlabs(Connection c, TaxRateConfig cfg) throws SQLException {
        String sql = "SELECT slab_type, lower_bound, upper_bound, fixed_amount, rate_percent FROM tax_slabs "
                + "WHERE tax_year = ? ORDER BY slab_type, lower_bound";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, cfg.getTaxYear());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cfg.addSlab(rs.getString("slab_type"), new TaxSlab(Jdbc.getMoney(rs, "lower_bound"),
                            Jdbc.getMoney(rs, "upper_bound"), Jdbc.getMoney(rs, "fixed_amount"),
                            rs.getBigDecimal("rate_percent")));
                }
            }
        }
    }

    @Override
    public List<Integer> getAvailableYears() {
        List<Integer> years = new ArrayList<>();
        try (Connection c = provider.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT tax_year FROM tax_rate_config ORDER BY tax_year");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                years.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Load tax years", e);
        }
        return years;
    }
}
