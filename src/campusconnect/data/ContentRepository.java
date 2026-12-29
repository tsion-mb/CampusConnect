package campusconnect.data;

import java.util.*;

/**
 * Rows of the editable content tables. Table and column names come only from the fixed
 * {@link Table} list; every value is bound through a prepared statement.
 */
public class ContentRepository {
    /** The editable tables and their columns. */
    public enum Table {
        /**
         * Academic calendar events.
         */
        CALENDAR("calendar_events", "start_date, id", "quarter", "code", "title", "start_date", "end_date", "tentative"),
        /**
         * Dining hall meal times.
         */
        MEALS("meal_times", "start_time", "meal", "start_time", "end_time"),
        /**
         * Saved question bank.
         */
        QUESTIONS("questions", "category, id", "category", "text", "text_am"),
        /**
         * Academic departments.
         */
        DEPARTMENTS("departments", "id", "code", "name", "description", "source"),
        /**
         * Service contacts.
         */
        CONTACTS("contacts", "id", "code", "name", "description", "email", "phone", "website", "location_id"),
        PATHS("path_segments", "id", "from_code", "to_code", "kind", "enabled", "note"),
        NODES("path_nodes", "id", "code", "latitude", "longitude", "location_id");

        /** SQL table name. */
        public final String sql;
        private final String order;
        /** Editable column names. */
        public final List<String> columns;

        Table(String sql, String order, String... columns) {
            this.sql = sql;
            this.order = order;
            this.columns = List.of(columns);
        }
    }

    /**
     * One row of an editable table; missing values are empty strings.
     * @param id database id
     * @param values column values by name
     */
    public record Row(int id, Map<String, String> values) {
        /**
         * Returns one column value.
         * @param column column name
         * @return the value, never null
         */
        public String get(String column) { return values.getOrDefault(column, ""); }
    }

    private final DatabaseConnection db;

    /**
     * Creates this object from the database to use.
     *
     * @param db the database to use
     */
    public ContentRepository(DatabaseConnection db) { this.db = db; }

    /**
     * Reads all rows of a table in display order.
     * @param t which content table
     * @return the rows
     */
    public List<Row> all(Table t) {
        return db.query("SELECT * FROM " + t.sql + " ORDER BY " + t.order, r -> {
            Map<String, String> values = new HashMap<>();
            for (String c : t.columns) values.put(c, Objects.toString(r.getString(c), ""));
            return new Row(r.getInt("id"), values);
        });
    }

    /**
     * Inserts when id is 0, otherwise updates.
     * @param t which content table
     * @param id database id
     * @param values column values by name
     * @return the row id
     */
    public int save(Table t, int id, Map<String, String> values) {
        List<Object> args = new ArrayList<>();
        for (String c : t.columns) {
            String v = values.getOrDefault(c, "").trim();
            args.add(v.isEmpty() && Set.of("location_id", "latitude", "longitude").contains(c) ? null : v);
        }
        if (id == 0)
            return db.insert("INSERT INTO " + t.sql + "(" + String.join(",", t.columns) + ") VALUES("
                    + String.join(",", Collections.nCopies(args.size(), "?")) + ")", args.toArray());
        args.add(id);
        db.update("UPDATE " + t.sql + " SET " + String.join("=?,", t.columns) + "=? WHERE id=?", args.toArray());
        return id;
    }

    /**
     * Deletes a row.
     * @param t which content table
     * @param id database id
     * @return true if a row was removed
     */
    public boolean delete(Table t, int id) { return db.update("DELETE FROM " + t.sql + " WHERE id=?", id) == 1; }
}
