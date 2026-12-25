package com.fiscalis.dao.mysql;

import com.fiscalis.dao.DataAccessException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates the database and tables on startup (everything IF NOT EXISTS) and seeds the demo
 * data once when the users table is empty. reset() drops everything first (used by the smoke tests).
 */
public class SchemaInitializer {

    private final ConnectionProvider provider;
    private final DemoDataSeeder seeder;

    public SchemaInitializer(ConnectionProvider provider, DemoDataSeeder seeder) {
        this.provider = provider;
        this.seeder = seeder;
    }

    /** Returns true when demo data was seeded during this call. */
    public boolean initialize() {
        createDatabase();
        runSchema();
        if (countUsers() == 0) {
            seeder.seed();
            return true;
        }
        return false;
    }

    /** Drops the whole database and builds it again with fresh demo data. */
    public void reset() {
        try (Connection c = provider.getServerConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS `" + provider.getDbName() + "`");
        } catch (SQLException e) {
            throw Jdbc.wrap("Drop database", e);
        }
        initialize();
    }

    private void createDatabase() {
        try (Connection c = provider.getServerConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + provider.getDbName() + "` CHARACTER SET utf8mb4");
        } catch (SQLException e) {
            throw Jdbc.wrap("Create database", e);
        }
    }

    private void runSchema() {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            for (String sql : readStatements()) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw Jdbc.wrap("Run schema.sql", e);
        }
    }

    private int countUsers() {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Jdbc.wrap("Count users", e);
        }
    }

    /** Skips "--" lines and splits on ";" at the end of a line. */
    private List<String> readStatements() {
        List<String> statements = new ArrayList<>();
        try (InputStream in = SchemaInitializer.class.getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new DataAccessException("db/schema.sql not found on the classpath");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder current = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                    continue;
                }
                current.append(line).append('\n');
                if (trimmed.endsWith(";")) {
                    String sql = current.toString().trim();
                    statements.add(sql.substring(0, sql.length() - 1));
                    current.setLength(0);
                }
            }
        } catch (IOException e) {
            throw new DataAccessException("Cannot read schema.sql", e);
        }
        return statements;
    }
}
