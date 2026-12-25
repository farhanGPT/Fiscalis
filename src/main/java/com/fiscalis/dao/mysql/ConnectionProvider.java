package com.fiscalis.dao.mysql;

import com.fiscalis.dao.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Reads db.properties once and opens a new JDBC connection per call
 * (every DAO method uses try-with-resources, so connections are always closed).
 */
public class ConnectionProvider {

    private static final String OPTIONS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Karachi";

    private final String host;
    private final String port;
    private final String dbName;
    private final String user;
    private final String password;

    public ConnectionProvider() {
        Properties p = new Properties();
        try (InputStream in = ConnectionProvider.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new DataAccessException("db.properties not found on the classpath");
            }
            p.load(in);
        } catch (IOException e) {
            throw new DataAccessException("Cannot read db.properties", e);
        }
        this.host = setting(p, "FISCALIS_DB_HOST", "db.host", "localhost");
        this.port = setting(p, "FISCALIS_DB_PORT", "db.port", "3306");
        this.dbName = setting(p, "FISCALIS_DB_NAME", "db.name", "fiscalis");
        this.user = setting(p, "FISCALIS_DB_USER", "db.user", "root");
        this.password = setting(p, "FISCALIS_DB_PASSWORD", "db.password", "");
    }

    private static String setting(Properties p, String env, String key, String fallback) {
        String value = System.getenv(env);
        return value == null || value.isBlank() ? p.getProperty(key, fallback) : value;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + dbName + OPTIONS, user, password);
    }

    /** Connection without a default database, used only for CREATE / DROP DATABASE. */
    public Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + OPTIONS, user, password);
    }

    public String getDbName() {
        return dbName;
    }

    public String describe() {
        return user + "@" + host + ":" + port + "/" + dbName;
    }
}
