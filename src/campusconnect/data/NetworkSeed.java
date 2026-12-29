package campusconnect.data;

import campusconnect.data.ContentRepository.Table;
import campusconnect.model.CampusLocation;
import java.util.*;

/**
 * Version 4: the three gates and the walking network traced from the team's annotated campus map.
 * Traced points are approximate; facility positions always come from their own coordinates.
 * Also removes the administrator accounts of earlier versions, which used a published password.
 *
 * @author CampusConnect, Group 4
 */
public final class NetworkSeed {
    private NetworkSeed() { }

    /* Shape points in annotated-screenshot pixels: name,x,y. */
    private static final String POINTS = "R1,330,132 R2,375,135 R3,393,163 R4,405,200 R5,413,218 R6,422,238 R7,428,268 "
            + "R8,432,296 R9,440,340 R10,448,372 R11,453,385 R12,461,408 R13,464,420 R14,470,470 R15,487,541 R16,495,552 "
            + "R17,505,575 R18,515,603 R19,520,620 R20,535,660 R21,550,688 J1,113,284 AG1,102,230 M1,303,215 M2,225,243 "
            + "M3,290,170 LB,398,160 LL,393,190 CL1,478,240 GY1,484,265 GY2,491,297 GZ1,486,318 GZ2,522,320 GZ3,527,342 "
            + "LA1,505,349 LA2,513,368 LA3,552,348 D51,485,368 D52,488,383 D53,527,386 D61,520,401 D62,590,403 "
            + "DH1,525,413 DH2,528,440 EL1,443,405 CP1,355,258 ND1,550,537 LE1,440,569 F1,612,590 F2,665,585 F3,705,587 "
            + "B1,600,620 B2,595,660 END,588,708";

    /* Each line is one drawn stroke; '|' separates the stops. */
    private static final String[] ROADS = {
            "Main Gate|R1|R2|R3|R4|R5|R6|R7|R8|R9|R10|R11|R12|R13|R14|R15|R16|R17|R18|R19|R20|R21"};
    private static final String[] PATHS = {
            "Main Gate|M3|M1|M2|J1|Administration Office", "Administration Building Gate|AG1|J1",
            "R3|LB|Library", "R3|LL|Lounge", "Library|Lounge", "R5|CL1|Clinic", "R6|CP1|Computer Lab Building",
            "R7|GY1|GY2|Gym", "R8|GZ1|GZ2|GZ3|Game Zone", "R10|LA1|LA2|LA3|Laundry",
            "R11|D51|D52|D53|Student Dorm Block 05", "R12|D61|D62|Student Dorm Block 06", "R13|DH1|DH2|Dining Hall",
            "R12|EL1|Electronics Lab Building", "R16|ND1|New Dorm Building (under construction)",
            "R15|LE1|Lecture Hall", "R18|F1|F2|F3|Football Field", "F1|B1|B2|END"};

    /**
     * Upgrades a database once.
     *
     * @param db database to upgrade
     */
    public static void apply(DatabaseConnection db) {
        if (db.count("PRAGMA user_version") >= 4) return;
        if (db.count("SELECT count(*) FROM pragma_table_info('admin_users') WHERE name='role'") == 0)
            db.update("ALTER TABLE admin_users ADD COLUMN role TEXT NOT NULL DEFAULT 'ADMIN'");
        db.update("DELETE FROM admin_users");
        LocationRepository places = new LocationRepository(db);
        db.update("UPDATE locations SET name='Administration Office' WHERE name='Admin Office'");
        db.update("INSERT OR IGNORE INTO location_aliases SELECT id,'admin office' FROM locations WHERE name='Administration Office'");
        db.update("UPDATE locations SET category='Gate' WHERE name='Main Gate'");
        db.update("INSERT OR IGNORE INTO location_aliases SELECT id,'gate' FROM locations WHERE name='Main Gate'");
        gate(places, "Administration Building Gate", 8.900866, 38.818958,
                "gate", "admin gate", "admin building gate", "administration gate");
        gate(places, "Back Gate", 8.894944, 38.824260, "gate", "back door", "rear gate");

        ContentRepository repo = new ContentRepository(db);
        Map<String, Integer> ids = new HashMap<>();
        places.findAll().forEach(l -> ids.put(l.getName(), l.getId()));
        Set<String> nodes = new HashSet<>();
        for (String p : POINTS.split(" ")) {
            String[] v = p.split(",");
            // Scale fitted to the plotted Main Gate and Football Field markers on the screenshot.
            double latitude = 8.901429 - (Integer.parseInt(v[2]) - 126) * (8.901429 - 8.898077) / 504;
            double longitude = 38.820501 + (Integer.parseInt(v[1]) - 276) * (38.823347 - 38.820501) / 436;
            add(repo, Table.NODES, v[0], String.format(Locale.ROOT, "%.6f", latitude),
                    String.format(Locale.ROOT, "%.6f", longitude), "");
            nodes.add(v[0]);
        }
        ids.forEach((name, id) -> {
            add(repo, Table.NODES, name, "", "", String.valueOf(id));
            nodes.add(name);
        });
        for (String line : ROADS) stroke(repo, nodes, line, "road");
        for (String line : PATHS) stroke(repo, nodes, line, "path");
        if (nodes.contains("Back Gate"))
            add(repo, Table.PATHS, "END", "Back Gate", "path", "no",
                    "Not on the annotated map. Enable only after checking this stretch on site.");
        db.update("PRAGMA user_version = 4");
    }

    private static void gate(LocationRepository places, String name, double lat, double lng, String... aliases) {
        if (places.findAll().stream().anyMatch(l -> l.getName().equalsIgnoreCase(name))) return;
        places.save(new CampusLocation(0, name, "Gate", "", "Campus gate.", "", lat, lng, false, List.of(aliases)));
    }

    private static void stroke(ContentRepository repo, Set<String> nodes, String line, String kind) {
        String[] stops = line.split("\\|");
        for (int i = 1; i < stops.length; i++)
            if (nodes.contains(stops[i - 1]) && nodes.contains(stops[i]))
                add(repo, Table.PATHS, stops[i - 1], stops[i], kind, "yes", "Traced from the annotated map");
    }

    private static void add(ContentRepository repo, Table t, String... values) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < values.length; i++) map.put(t.columns.get(i), values[i]);
        repo.save(t, 0, map);
    }
}
