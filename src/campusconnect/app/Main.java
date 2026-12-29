package campusconnect.app;

import campusconnect.ui.MainFrame;
import java.io.File;
import java.nio.file.Path;
import javax.swing.*;

/**
 * Application entry point.
 */
public class Main {
    /**
     * The same database is used from the packaged jar and from an IDE: database/campusconnect.db
     * beside the jar or in the project folder, wherever the application is started from.
     */
    static Path databasePath() throws Exception {
        String custom = System.getProperty("campusconnect.db");
        if (custom != null) return Path.of(custom);
        File code = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        return databasePath(code.toPath(), Path.of("").toAbsolutePath());
    }

    /** code is the jar or the compiled-classes folder; working is the folder the program was started in. */
    static Path databasePath(Path code, Path working) {
        boolean jar = code.toFile().isFile();
        Path start = jar ? code.toAbsolutePath().getParent() : code.toAbsolutePath();
        if (jar && start.resolve("database").toFile().isDirectory())
            return start.resolve("database").resolve("campusconnect.db");
        // An IDE runs classes from a build folder, so look upwards for the project folder.
        for (Path from : new Path[]{start, working})
            for (Path p = from; p != null; p = p.getParent())
                if (p.resolve("resources").resolve("schema.sql").toFile().isFile()
                        && p.resolve("database").toFile().isDirectory())
                    return p.resolve("database").resolve("campusconnect.db");
        return (jar ? start : working).resolve("database").resolve("campusconnect.db");
    }

    /**
     * Starts the window, or only initialises the database with --init.
     * @param args values for the placeholders
     */
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--init")) {
            new AppContext(databasePath());
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                new MainFrame(new AppContext(databasePath())).showWindow();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "CampusConnect could not start",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
