package com.bank.dao;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Holds the JDBC URL, hands out connections and creates the schema on first run. */
public class Database {

    /** A block of SQL work that runs inside one database transaction. */
    public interface SqlWork {
        void run(Connection connection) throws SQLException;
    }

    private final String url;

    public Database(String url) {
        this.url = url;
    }

    /** A database stored in a file (survives restarts). Path example: ./data/bank */
    public static Database file(String path) {
        return new Database("jdbc:h2:file:" + path);
    }

    /** A throw-away database that lives in memory (used by the tests). */
    public static Database inMemory(String name) {
        return new Database("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /** Create the tables from schema.sql if they do not exist yet. */
    public void initSchema() {
        try (Connection c = getConnection()) {
            if (!tablesExist(c)) {
                runScript(c, readSchema());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not initialise the database schema", e);
        }
    }

    /** Runs the work inside a transaction: commit on success, eja rollback on any failure. */
    public void inTransaction(SqlWork work) {
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                work.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database transaction failed", e);
        }
    }

    private boolean tablesExist(Connection c) {
        try (Statement st = c.createStatement()) {
            st.executeQuery("SELECT COUNT(*) FROM customers").close();
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private String readSchema() {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new DataAccessException("schema.sql not found on the classpath", null);
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().startsWith("--")) {
                    sb.append(line).append('\n');
                }
            }
            return sb.toString();
        } catch (IOException e) {
            throw new DataAccessException("Could not read schema.sql", e);
        }
    }

    private void runScript(Connection c, String script) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) {
                    st.execute(sql.trim());
                }
            }
        }
    }
}
