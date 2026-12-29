package campusconnect.data;

import campusconnect.model.CampusLocation;
import java.util.*;

/**
 * Adds the collected campus locations and sample map. Runs once per database
 * (PRAGMA user_version), so restarting never duplicates rows or undoes admin edits.
 */
public final class CampusSeed {
    private CampusSeed() { }

    /** name, old name, category, latitude, longitude, status, description, aliases (separated by ;) */
    private static final String[][] PLACES = {
        {"Main Gate", "SIT main campus", "Entrance", "8.901429", "38.820501", "active", "Main entrance and default starting point.", "gate;entrance"},
        {"Library", "SIT Library", "Study", "8.901177", "38.821728", "active", "Campus library with room for more than 500 students.", "reading room"},
        {"Gym", "SIT Gym", "Sport", "8.900375", "38.822274", "active", "Campus gym.", "gymnasium;fitness centre"},
        {"Student Dorm Block 05", "Building 05", "Residence", "8.899825", "38.822397", "active", "Student dormitory.", "block 05;building 05;dorm 05;dorm;dormitory;B05"},
        {"Student Dorm Block 06", "Building 06", "Residence", "8.899463", "38.822620", "active", "Student dormitory.", "block 06;building 06;dorm 06;dorm;dormitory;B06"},
        {"Dining Hall", "Dining Hall", "Dining", "8.899312", "38.822166", "active", "Campus dining hall.", "cafeteria;canteen;cafe"},
        {"Laundry", "", "Service", "8.900018", "38.822723", "active", "Laundry.", "laundry room;washing"},
        {"Lounge", "", "Social", "8.901049", "38.821712", "active", "Lounge.", "student lounge;common room"},
        {"Clinic", "", "Health", "8.900708", "38.821905", "active", "Campus clinic.", "health centre;nurse;doctor"},
        {"Game Zone", "", "Recreation", "8.900122", "38.822179", "active", "Game zone.", "games room;game room"},
        {"Lecture Hall", "", "Academic", "8.898377", "38.821341", "active", "Lecture hall.", "lecture room;classroom"},
        {"Electronics Lab Building", "", "Laboratory", "8.899429", "38.821275", "active", "Electronics laboratories.", "electronics lab;lab"},
        {"Computer Lab Building", "", "Laboratory", "8.900459", "38.820716", "active", "Computer laboratories.", "computer lab;ICT lab;lab"},
        {"Admin Office", "", "Administration", "8.900140", "38.819467", "active", "Administration office.", "administration;administrative office"},
        {"Football Field", "", "Sport", "8.898077", "38.823347", "active", "Football field.", "football pitch;stadium;soccer field"},
        {"New Dorm Building (under construction)", "", "Residence", "8.898812", "38.822801", "under construction", "New dormitory, still being built.", "new dorm;new dorm building;new dormitory;dorm"}};

    /**
     * Adds the collected locations and sample route to a database once.
     * @param db database to use
     */
    public static void apply(DatabaseConnection db) {
        if (db.count("PRAGMA user_version") >= 2) return;
        LocationRepository repo = new LocationRepository(db);
        Map<String, Integer> ids = new HashMap<>();
        for (String[] p : PLACES) {
            int id = find(repo, p[0], p[1]);
            repo.save(new CampusLocation(id, p[0], p[2], "", p[6], "", Double.valueOf(p[3]), Double.valueOf(p[4]),
                    false, Arrays.asList(p[7].split(";")), p[5]));
            ids.put(p[0], find(repo, p[0], ""));
        }
        // The first version had a generic "SIT Dorm"; its information now points to Block 05.
        int oldDorm = find(repo, "SIT Dorm", "");
        if (oldDorm != 0) {
            db.update("UPDATE information SET location_id=? WHERE location_id=?", ids.get("Student Dorm Block 05"), oldDorm);
            repo.delete(oldDorm);
        }
        db.update("INSERT OR IGNORE INTO campus_maps(name,version,asset,description) VALUES(?,?,?,?)",
                "SIT sample campus map", 1, "/map/sit_campus_map.png",
                "Schematic plotted from coordinates collected in Google Maps. North is up. Routes are not verified paths.");
        db.update("INSERT OR IGNORE INTO settings VALUES('walking_speed_mps','1.0')");
        db.update("INSERT OR IGNORE INTO settings VALUES('default_start_id',?)", String.valueOf(ids.get("Main Gate")));
        db.update("PRAGMA user_version = 2");
    }

    private static int find(LocationRepository repo, String name, String oldName) {
        for (CampusLocation l : repo.findAll())
            if (l.getName().equalsIgnoreCase(name) || l.getName().equalsIgnoreCase(oldName)) return l.getId();
        return 0;
    }
}
