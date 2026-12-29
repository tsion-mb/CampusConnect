package campusconnect.data;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Opens SQLite connections, creates the schema, and runs prepared statements. */
public class DatabaseConnection {
    private final String url;

    /**
     * Turns one result row into an object.
     */
    public interface RowMapper<T> { T map(ResultSet row) throws SQLException; }

    /**
     * Opens the database file and creates missing tables.
     * @param file file
     */
    public DatabaseConnection(Path file) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            Files.createDirectories(parent);
            url = "jdbc:sqlite:" + file.toAbsolutePath();
            initialize();
        } catch (Exception e) {
            throw new DataException("The database could not be opened: " + e.getMessage(), e);
        }
    }

    /**
     * Opens a connection with foreign keys enabled.
     * @return a new connection the caller closes
     */
    public Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("PRAGMA busy_timeout = 3000");
        }
        return c;
    }

    private void initialize() throws Exception {
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/schema.sql");
             Connection c = getConnection(); Statement s = c.createStatement()) {
            if (in == null) throw new IllegalStateException("schema.sql is missing");
            for (String sql : new String(in.readAllBytes(), StandardCharsets.UTF_8).split(";"))
                if (!sql.isBlank()) s.execute(sql);
            // Databases made by the first version have no status column.
            boolean hasStatus = false;
            try (ResultSet r = s.executeQuery("PRAGMA table_info(locations)")) {
                while (r.next()) hasStatus |= r.getString("name").equals("status");
            }
            if (!hasStatus) s.execute("ALTER TABLE locations ADD COLUMN status TEXT NOT NULL DEFAULT 'active'");
        }
    }

    /**
     * Runs a prepared SELECT.
     * @param sql statement with ? placeholders
     * @param mapper mapper
     * @param args values for the placeholders
     * @param <T> the item type
     * @return the mapped rows
     */
    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
        try (Connection c = getConnection(); PreparedStatement p = prepare(c, sql, args);
             ResultSet r = p.executeQuery()) {
            List<T> out = new ArrayList<>();
            while (r.next()) out.add(mapper.map(r));
            return out;
        } catch (SQLException e) {
            throw fail(e);
        }
    }

    /**
     * Runs a query that returns one number.
     * @param sql statement with ? placeholders
     * @param args values for the placeholders
     * @return that number
     */
    public int count(String sql, Object... args) {
        return query(sql, r -> r.getInt(1), args).get(0);
    }

    /**
     * Runs a prepared statement that changes data.
     * @param sql statement with ? placeholders
     * @param args values for the placeholders
     * @return the affected row count
     */
    public int update(String sql, Object... args) {
        try (Connection c = getConnection(); PreparedStatement p = prepare(c, sql, args)) {
            return p.executeUpdate();
        } catch (SQLException e) {
            throw fail(e);
        }
    }

    /**
     * Runs a prepared INSERT.
     * @param sql statement with ? placeholders
     * @param args values for the placeholders
     * @return the generated id
     */
    public int insert(String sql, Object... args) {
        try (Connection c = getConnection(); PreparedStatement p = prepare(c, sql, args)) {
            p.executeUpdate();
            try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
                r.next();
                return r.getInt(1);
            }
        } catch (SQLException e) {
            throw fail(e);
        }
    }

    static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
        return p;
    }

    static DataException fail(SQLException e) {
        String m = String.valueOf(e.getMessage());
        return new DataException(m.contains("UNIQUE") ? "A record with that name already exists."
                : "Database error: " + m, e);
    }
}
