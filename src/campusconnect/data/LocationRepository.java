package campusconnect.data;

import campusconnect.model.CampusLocation;
import java.sql.*;
import java.util.*;

/** CRUD for campus locations and their aliases. */
public class LocationRepository {
    private final DatabaseConnection db;

    /**
     * Creates the repository.
     * @param db database to use
     */
    public LocationRepository(DatabaseConnection db) { this.db = db; }

    /**
     * Reads all locations with their aliases.
     * @return the locations
     */
    public List<CampusLocation> findAll() {
        Map<Integer, List<String>> aliases = new HashMap<>();
        db.query("SELECT location_id, alias FROM location_aliases", r ->
                aliases.computeIfAbsent(r.getInt(1), k -> new ArrayList<>()).add(r.getString(2)));
        return db.query("SELECT * FROM locations ORDER BY id", r -> new CampusLocation(r.getInt("id"),
                r.getString("name"), r.getString("category"), r.getString("department"),
                r.getString("description"), r.getString("landmarks"), number(r, "latitude"),
                number(r, "longitude"), r.getInt("verified") == 1,
                aliases.getOrDefault(r.getInt("id"), List.of()), r.getString("status")));
    }

    /**
     * Looks up one location.
     * @param id database id
     * @return the location, if found
     */
    public Optional<CampusLocation> findById(int id) {
        return findAll().stream().filter(l -> l.getId() == id).findFirst();
    }

    private static Double number(ResultSet r, String column) throws SQLException {
        double v = r.getDouble(column);
        return r.wasNull() ? null : v;
    }

    /**
     * Saves a location and its aliases in one transaction.
     * @param l the location
     * @return the location id
     */
    public int save(CampusLocation l) {
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            int id = l.getId();
            Object[] v = {l.getName(), l.getCategory(), l.getDepartment(), l.getDescription(), l.getLandmarks(),
                    l.getLatitude(), l.getLongitude(), l.isVerified() ? 1 : 0, l.getStatus()};
            String sql = id == 0
                    ? "INSERT INTO locations(name,category,department,description,landmarks,latitude,longitude,verified,status) VALUES(?,?,?,?,?,?,?,?,?)"
                    : "UPDATE locations SET name=?,category=?,department=?,description=?,landmarks=?,latitude=?,longitude=?,verified=?,status=? WHERE id=" + id;
            try (PreparedStatement p = DatabaseConnection.prepare(c, sql, v)) {
                p.executeUpdate();
            }
            if (id == 0) try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
                r.next();
                id = r.getInt(1);
            }
            try (PreparedStatement p = DatabaseConnection.prepare(c, "DELETE FROM location_aliases WHERE location_id=?", id)) {
                p.executeUpdate();
            }
            for (String alias : l.getAliases()) {
                if (alias.isBlank()) continue;
                try (PreparedStatement p = DatabaseConnection.prepare(c,
                        "INSERT OR IGNORE INTO location_aliases VALUES(?,?)", id, alias.trim())) {
                    p.executeUpdate();
                }
            }
            c.commit();
            return id;
        } catch (SQLException e) {
            throw DatabaseConnection.fail(e);
        }
    }

    /**
     * Deletes a location.
     * @param id database id
     * @return true if it existed
     */
    public boolean delete(int id) {
        return db.update("DELETE FROM locations WHERE id=?", id) == 1;
    }
}
