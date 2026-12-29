package campusconnect.data;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Copies an existing database to database/backups/ before a one-time upgrade changes it. */
public final class DatabaseBackup {
    private DatabaseBackup() { }

    /**
     * Makes the copy. If it cannot be made, the upgrade does not run.
     *
     * @param file the database about to be opened; nothing happens if it is new or up to date
     */
    public static void beforeUpgrade(Path file) {
        try {
            if (!Files.exists(file) || Files.size(file) == 0) return;
            try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
                 Statement s = c.createStatement()) {
                int version;
                try (ResultSet r = s.executeQuery("PRAGMA user_version")) {
                    r.next();
                    version = r.getInt(1);
                }
                if (version >= MapSeed.VERSION) return;
                Path folder = file.toAbsolutePath().getParent().resolve("backups");
                Files.createDirectories(folder);
                String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
                Path copy = folder.resolve("campusconnect-v" + version + "-" + stamp + ".db");
                s.execute("VACUUM INTO '" + copy.toString().replace("'", "''") + "'");
            }
        } catch (Exception e) {
            throw new DataException("The database could not be backed up, so nothing was changed: " + e.getMessage(), e);
        }
    }
}
