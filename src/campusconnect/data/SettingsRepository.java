package campusconnect.data;

/** Saved user preferences (key and value). */
public class SettingsRepository {
    private final DatabaseConnection db;

    /**
     * Creates this object from the database to use.
     *
     * @param db the database to use
     */
    public SettingsRepository(DatabaseConnection db) { this.db = db; }

    /**
     * Reads a preference.
     * @param key setting name
     * @param fallback value used if none is saved
     * @return the saved value or the fallback
     */
    public String get(String key, String fallback) {
        return db.query("SELECT value FROM settings WHERE key=?", r -> r.getString(1), key).stream().findFirst().orElse(fallback);
    }

    /**
     * Saves a preference.
     * @param key setting name
     * @param value value
     */
    public void put(String key, String value) { db.update("INSERT OR REPLACE INTO settings VALUES(?,?)", key, value); }
}
