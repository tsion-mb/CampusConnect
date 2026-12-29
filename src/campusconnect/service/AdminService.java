package campusconnect.service;

import campusconnect.data.*;
import campusconnect.i18n.I18n;
import campusconnect.model.*;
import java.security.MessageDigest;

/** Administrator operations. Every change requires a successful login first. */
public class AdminService {
    private final DatabaseConnection db;
    private final InformationRepository information;
    private final LocationRepository locations;
    private final NavigationService navigation;
    private String user;
    private int failures;
    private long lockedUntil;

    /**
     * Creates the service. No account is created automatically.
     *
     * @param db database
     * @param i information repository
     * @param l location repository
     * @param n navigation service
     */
    public AdminService(DatabaseConnection db, InformationRepository i, LocationRepository l, NavigationService n) {
        this.db = db;
        information = i;
        locations = l;
        navigation = n;
    }

    /**
     * Tells whether any administrator account has been set up.
     *
     * @return true if at least one exists
     */
    public boolean hasAdmin() { return db.count("SELECT count(*) FROM admin_users") > 0; }

    /**
     * First-time setup: creates the only account that can be made without signing in.
     * The existence check and the insert are one SQL statement, so two attempts at the same
     * moment (or from two open copies of the application) cannot both succeed.
     *
     * @param username login name
     * @param password at least 8 characters; only its salted hash is stored
     * @param confirmation the password typed again
     * @throws IllegalArgumentException if a value is unacceptable or the passwords differ
     * @throws IllegalStateException if an administrator already exists
     */
    public void registerFirstAdmin(String username, char[] password, char[] confirmation) {
        validate(username, password);
        if (!java.util.Arrays.equals(password, confirmation))
            throw new IllegalArgumentException(I18n.t("auth.mismatch"));
        if (insertAdmin(username, password, " WHERE NOT EXISTS (SELECT 1 FROM admin_users)") == 0)
            throw new IllegalStateException(I18n.t("auth.exists"));
    }

    /**
     * Adds a further administrator; only a signed-in administrator may do this.
     *
     * @param username login name
     * @param password at least 8 characters
     * @throws SecurityException if no administrator is signed in
     * @throws IllegalArgumentException if the name or password is unacceptable
     */
    public void createAdmin(String username, char[] password) {
        requireLogin();
        validate(username, password);
        insertAdmin(username, password, "");
    }

    private static void validate(String username, char[] password) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException(I18n.t("auth.nouser"));
        if (password == null || password.length < 8) throw new IllegalArgumentException(I18n.t("auth.short"));
    }

    private int insertAdmin(String username, char[] password, String condition) {
        String salt = PasswordHasher.newSalt();
        return db.update("INSERT INTO admin_users(username,salt,password_hash,role) SELECT ?,?,?,'ADMIN'" + condition,
                username.trim(), salt, PasswordHasher.hash(password, salt));
    }

    /**
     * Tells whether sign-in is paused after repeated wrong attempts.
     *
     * @return true while paused
     */
    public boolean isLocked() { return System.currentTimeMillis() < lockedUntil; }

    /**
     * Signs in; after five wrong attempts, sign-in pauses for 30 seconds.
     *
     * @param username login name
     * @param password password
     * @return true on success
     */
    public boolean login(String username, char[] password) {
        if (isLocked() || username == null) return false;
        var rows = db.query("SELECT salt,password_hash FROM admin_users WHERE username=? AND role='ADMIN'",
                r -> new String[]{r.getString(1), r.getString(2)}, username.trim());
        boolean ok = !rows.isEmpty() && MessageDigest.isEqual(rows.get(0)[1].getBytes(),
                PasswordHasher.hash(password, rows.get(0)[0]).getBytes());
        user = ok ? username.trim() : null;
        failures = ok ? 0 : failures + 1;
        if (failures >= 5) {
            lockedUntil = System.currentTimeMillis() + 30_000;
            failures = 0;
        }
        return ok;
    }

    /**
     * Returns the current role.
     *
     * @return ADMIN when signed in, otherwise STUDENT
     */
    public Role role() { return user == null ? Role.STUDENT : Role.ADMIN; }

    /**
     * Removes a question from the unanswered list.
     *
     * @param id question id
     * @throws SecurityException if no administrator is signed in
     */
    public void dismissQuestion(int id) {
        requireLogin();
        new ConversationRepository(db).dismiss(id);
    }

    /**
     * Signs the administrator out.
     */
    public void logout() { user = null; }

    private void requireLogin() {
        if (user == null) throw new SecurityException(I18n.t("admin.denied"));
    }

    /**
     * Replaces the signed-in administrator's password (at least 8 characters).
     * @param next next
     * @throws SecurityException if no administrator is signed in
     * @throws IllegalArgumentException if a value is invalid
     */
    public void changePassword(char[] next) {
        requireLogin();
        if (next.length < 8) throw new IllegalArgumentException("Use at least 8 characters.");
        String salt = PasswordHasher.newSalt();
        db.update("UPDATE admin_users SET salt=?, password_hash=? WHERE username=?",
                salt, PasswordHasher.hash(next, salt), user);
    }

    /**
     * Validates and stores a calendar, meal, question, department or contact row.
     * @param table which content table
     * @param id database id
     * @param values column values by name
     * @return the row id
     * @throws SecurityException if no administrator is signed in
     * @throws IllegalArgumentException if a value is invalid
     */
    public int saveContent(ContentRepository.Table table, int id, java.util.Map<String, String> values) {
        requireLogin();
        for (String column : table.columns) {
            String v = values.getOrDefault(column, "").trim();
            boolean optional = java.util.Set.of("text_am", "email", "phone", "website", "location_id", "description",
                    "latitude", "longitude", "note").contains(column);
            if (v.isEmpty() && !optional) throw new IllegalArgumentException(column + " is required.");
            if (v.isEmpty()) continue;
            if (column.endsWith("_date") && !v.matches("\\d{4}-\\d\\d-\\d\\d")) throw new IllegalArgumentException("Write dates as 2027-01-31.");
            if (column.endsWith("_date")) java.time.LocalDate.parse(v);
            if (column.endsWith("_time") && !v.matches("([01]\\d|2[0-3]):[0-5]\\d")) throw new IllegalArgumentException("Write times as 07:15 or 18:00.");
            if (column.equals("email") && !v.matches("[^@ ]+@[^@ ]+\\.[^@ ]+")) throw new IllegalArgumentException("That email address is not valid.");
            if (column.equals("website") && !v.startsWith("https://") && !v.startsWith("http://")) throw new IllegalArgumentException("Websites start with https://");
        }
        return new ContentRepository(db).save(table, id, values);
    }

    /**
     * Removes a content row.
     * @param table which content table
     * @param id database id
     * @return true if a row was removed
     * @throws SecurityException if no administrator is signed in
     */
    public boolean deleteContent(ContentRepository.Table table, int id) {
        requireLogin();
        return new ContentRepository(db).delete(table, id);
    }

    /**
     * Stores the optional Amharic answer of a record.
     * @param id database id
     * @param answer answer text
     * @throws SecurityException if no administrator is signed in
     */
    public void setAmharicAnswer(int id, String answer) { requireLogin(); information.setAmharicAnswer(id, answer); }

    /**
     * Adds an information record.
     * @param item item
     * @return its new id
     * @throws SecurityException if no administrator is signed in
     */
    public int addInformation(InformationItem item) { requireLogin(); return information.addInformation(item); }
    /**
     * Updates an information record.
     * @param id database id
     * @param item item
     * @return true if it existed
     * @throws SecurityException if no administrator is signed in
     */
    public boolean updateInformation(int id, InformationItem item) { requireLogin(); return information.updateInformation(id, item); }
    /**
     * Deletes an information record.
     * @param id database id
     * @return true if it existed
     * @throws SecurityException if no administrator is signed in
     */
    public boolean deleteInformation(int id) { requireLogin(); return information.deleteInformation(id); }
    /**
     * Saves a location and refreshes stored route estimates.
     * @param l the location
     * @return the location id
     * @throws SecurityException if no administrator is signed in
     */
    public int saveLocation(CampusLocation l) {
        requireLogin();
        int id = locations.save(l);
        db.update("INSERT INTO path_nodes(code,location_id) SELECT ?,? WHERE NOT EXISTS "
                + "(SELECT 1 FROM path_nodes WHERE location_id=? OR code=?)", l.getName(), id, id, l.getName());
        return id;
    }

    /**
     * Changes the assumed walking speed.
     * @param metresPerSecond metresPerSecond
     * @throws SecurityException if no administrator is signed in
     */
    public void setWalkingSpeed(double metresPerSecond) {
        requireLogin();
        navigation.setWalkingSpeed(metresPerSecond);
    }
    /**
     * Deletes a location.
     * @param id database id
     * @return true if it existed
     * @throws SecurityException if no administrator is signed in
     */
    public boolean deleteLocation(int id) { requireLogin(); return locations.delete(id); }
}
