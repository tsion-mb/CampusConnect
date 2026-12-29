package campusconnect.data;

import java.sql.*;
import java.util.*;

/**
 * Version 5: the walking network re-traced from the annotated campus map, including the west
 * walkway, the Main Gate to Lounge path, the Gym/Laundry/dorm paths and the loop past the Lecture Hall.
 * Replaces only the segments an earlier version traced; segments an administrator added are kept.
 * Generated points are pixel positions on the annotated screenshot.
 *
 * @author CampusConnect, Group 4
 */
public final class MapSeed {
    private MapSeed() { }

    static final int VERSION = 5;
    private static final String TRACED = "Traced from the annotated map";
    private static final String UNCONFIRMED = "Unconfirmed on the annotated map. Enable only after checking on site.";

    /* Shape points: code,x,y in screenshot pixels. */
    private static final String POINTS = "P5_V01,394,228 P5_V02,440,228 P5_V03,464,231 P5_V04,486,236 P5_V05,492,249 P5_V06,495,270 "
            + "P5_V07,505,290 P5_V08,514,311 P5_V09,518,317 P5_V10,520,344 P5_V11,525,371 P5_V12,528,402 "
            + "P5_V13,532,428 P5_V14,535,441 P5_V15,542,457 P5_V16,545,470 P5_V17,547,473 P5_V18,549,483 "
            + "P5_V19,552,517 P5_V20,561,550 P5_V21,570,576 P5_V22,582,606 P5_V23,592,628 P5_V24,601,658 "
            + "P5_V25,606,688 P5_V26,619,718 P5_V27,632,734 P5_A1,422,200 P5_A2,463,198 P5_A3,476,208 P5_A4,480,229 "
            + "P5_A5,486,270 P5_A6,520,268 P5_LB1,546,241 P5_LO1,533,254 P5_LO2,531,262 P5_LO3,539,277 "
            + "P5_LO4,546,297 P5_LO5,561,288 P5_LO6,557,272 P5_CL1,561,312 P5_CL2,564,324 P5_CL3,572,318 "
            + "P5_GA1,569,338 P5_GA2,575,353 P5_GA3,578,370 P5_GA4,587,364 P5_GA5,622,354 P5_GE1,649,368 "
            + "P5_GE2,653,383 P5_G,665,392 P5_G1,680,383 P5_G2,690,395 P5_GB1,560,364 P5_GB2,571,366 P5_GB3,573,384 "
            + "P5_GB4,582,396 P5_GB5,603,391 P5_GB6,611,414 P5_H,625,410 P5_GB7,656,401 P5_LA1,589,417 "
            + "P5_LA2,598,437 P5_LA3,605,436 P5_K,626,423 P5_M,648,414 P5_LA4,667,401 P5_Z1,624,404 P5_N,630,447 "
            + "P5_Z2,638,461 P5_PJ,643,470 P5_DA1,570,435 P5_DA2,575,452 P5_DA3,606,445 P5_DA4,611,454 "
            + "P5_DA5,618,454 P5_DM,651,425 P5_DQ1,645,444 P5_Q,650,469 P5_S1,600,468 P5_SJ,672,469 P5_T0,593,483 "
            + "P5_U,611,479 P5_T1,632,478 P5_DH1,612,488 P5_W0,383,223 P5_W0b,387,250 P5_W0c,393,272 P5_W1,402,294 "
            + "P5_W2,410,315 P5_W3,419,325 P5_W4,419,337 P5_AB1,372,312 P5_AB2,358,317 P5_AB3,327,320 P5_AB4,292,333 "
            + "P5_AB5,262,344 P5_AB6,237,353 P5_AJ,220,357 P5_AO1,224,380 P5_AG3,213,327 P5_AG2,209,277 "
            + "P5_CE1,425,383 P5_CE2,448,417 P5_CE3,463,447 P5_CE4,479,481 P5_CR1,440,333 P5_CR2,487,317 "
            + "P5_ER1,522,476 P5_CE5,484,496 P5_EL1,503,518 P5_EL2,512,543 P5_EL3,524,570 P5_EL4,500,586 "
            + "P5_EL5,476,599 P5_EL6,489,631 P5_LH1,533,624 P5_LH2,567,605 P5_BK1,522,634 P5_BK2,533,674 "
            + "P5_BK3,541,685 P5_BK4,564,739 P5_BK5,574,759 P5_BL,593,759 P5_BR,667,758 P5_FU1,674,731 "
            + "P5_FU2,681,675 P5_F3,695,646 P5_NA1,641,596 P5_NB1,686,591 P5_NB2,635,609 P5_NB3,634,621 "
            + "P5_F1,642,653 P5_F4,747,640 P5_F5,778,643 P5_F6,782,653 P5_F7,788,660";

    /* The main road, one centre line between its two drawn edges. */
    private static final String ROAD = "Main Gate|P5_V01|P5_V02|P5_V03|P5_V04|P5_V05|P5_V06|P5_V07|P5_V08|P5_V09|P5_V10|P5_V11|P5_V12|P5_V13|P5_V14|P5_V15|P5_V16|P5_V17|P5_V18|P5_V19|P5_V20|P5_V21|P5_V22|P5_V23|P5_V24|P5_V25|P5_V26|P5_V27";

    /* Each line is one drawn pedestrian stroke; '|' separates the stops. */
    private static final String[] PATHS = {
            "Main Gate|P5_A1|P5_A2|P5_A3|P5_A4|P5_V04",
            "P5_A4|P5_A5|P5_V06|P5_A6|Lounge",
            "P5_V04|P5_LB1|Library",
            "Library|P5_LO1|P5_LO2|P5_LO3|P5_LO4|P5_LO5|P5_LO6|Lounge",
            "P5_V09|P5_CL1|P5_CL2|P5_CL3|Clinic",
            "P5_V10|P5_GA1|P5_GA2|P5_GA3|P5_GA4|P5_GA5|Gym",
            "Gym|P5_GE1|P5_GE2|P5_G",
            "P5_G|P5_G1|P5_G2|Laundry",
            "P5_V11|P5_GB1|P5_GB2|P5_GB3|P5_GB4|P5_GB5|P5_GB6|P5_H|P5_GB7|P5_G",
            "P5_V13|P5_LA1|P5_LA2|P5_LA3|P5_K|P5_M|P5_LA4|P5_G2",
            "Game Zone|P5_Z1|P5_H|P5_K|P5_N|P5_Z2|P5_PJ",
            "P5_V14|P5_DA1|P5_DA2|P5_DA3|P5_DA4|P5_DA5|P5_N|Student Dorm Block 05",
            "P5_M|P5_DM|Student Dorm Block 05",
            "Student Dorm Block 05|P5_DQ1|P5_Q",
            "P5_V17|P5_S1|P5_PJ|P5_Q|P5_SJ|Student Dorm Block 06",
            "P5_V18|P5_T0|P5_U|P5_T1|P5_SJ",
            "P5_U|P5_DH1|Dining Hall",
            "Main Gate|P5_W0|P5_W0b|P5_W0c|P5_W1|P5_W2|P5_W3|P5_W4|Computer Lab Building",
            "P5_W1|P5_AB1|P5_AB2|P5_AB3|P5_AB4|P5_AB5|P5_AB6|P5_AJ",
            "P5_AJ|P5_AO1|Administration Office",
            "P5_AJ|P5_AG3|P5_AG2|Administration Building Gate",
            "Computer Lab Building|P5_CE1|P5_CE2|P5_CE3|P5_CE4|Electronics Lab Building",
            "Computer Lab Building|P5_CR1|P5_CR2|P5_V08",
            "Electronics Lab Building|P5_ER1|P5_V16",
            "Electronics Lab Building|P5_CE5|P5_EL1|P5_EL2|P5_EL3|P5_EL4|P5_EL5|P5_EL6|Lecture Hall",
            "Lecture Hall|P5_LH1|P5_LH2|P5_V22",
            "Lecture Hall|P5_BK1|P5_BK2|P5_BK3|P5_BK4|P5_BK5|P5_BL",
            "P5_BR|P5_FU1|P5_FU2|P5_F3",
            "P5_V22|P5_NA1|New Dorm Building (under construction)",
            "New Dorm Building (under construction)|P5_NB1|P5_NB2|P5_NB3|P5_F1",
            "P5_V24|P5_F1|P5_F3|P5_F4|P5_F5|P5_F6|P5_F7|Football Field"};

    private static final double[] GATE_AS_DRAWN = {8.901309, 38.819366};

    /**
     * Upgrades a database once, in a single transaction.
     *
     * @param db database to upgrade
     */
    public static void apply(DatabaseConnection db) {
        if (db.count("PRAGMA user_version") >= VERSION) return;
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            // An administrator who checked the old Back Gate link on site keeps it switched on.
            boolean backGateConfirmed = count(c,
                    "SELECT count(*) FROM path_segments WHERE from_code='END' AND to_code='Back Gate' AND enabled='yes'") > 0;
            Set<String> old = new HashSet<>();
            try (PreparedStatement p = DatabaseConnection.prepare(c,
                    "SELECT from_code,to_code FROM path_segments WHERE note=? OR (from_code='END' AND to_code='Back Gate')", TRACED);
                 ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    old.add(r.getString(1));
                    old.add(r.getString(2));
                }
            }
            run(c, "DELETE FROM path_segments WHERE note=? OR (from_code='END' AND to_code='Back Gate')", TRACED);
            for (String code : old)
                run(c, "DELETE FROM path_nodes WHERE code=? AND location_id IS NULL AND NOT EXISTS "
                        + "(SELECT 1 FROM path_segments WHERE from_code=? OR to_code=?)", code, code, code);
            for (String point : POINTS.split(" ")) {
                String[] v = point.split(",");
                // Fitted to the plotted markers, which were drawn from the stored coordinates.
                double latitude = 8.901429 - (Integer.parseInt(v[2]) - 208) * (8.901429 - 8.898077) / 476;
                double longitude = 38.820501 + (Integer.parseInt(v[1]) - 375) * (38.823347 - 38.820501) / 412;
                run(c, "INSERT OR IGNORE INTO path_nodes(code,latitude,longitude) VALUES(?,?,?)", v[0],
                        Math.round(latitude * 1e6) / 1e6, Math.round(longitude * 1e6) / 1e6);
            }
            run(c, "INSERT OR IGNORE INTO path_nodes(code,location_id) SELECT name,id FROM locations l "
                    + "WHERE NOT EXISTS (SELECT 1 FROM path_nodes n WHERE n.location_id=l.id)");
            // The map draws this gate about 70 m from its recorded coordinates. The route follows the
            // drawing; the location record itself is not changed.
            run(c, "UPDATE path_nodes SET latitude=?, longitude=? WHERE code='Administration Building Gate' "
                    + "AND latitude IS NULL", GATE_AS_DRAWN[0], GATE_AS_DRAWN[1]);
            stroke(c, ROAD, "road", "yes", TRACED);
            for (String line : PATHS) stroke(c, line, "path", "yes", TRACED);
            stroke(c, "P5_BL|P5_BR", "path", "no", UNCONFIRMED);
            stroke(c, "P5_BR|Back Gate", "path", backGateConfirmed ? "yes" : "no", UNCONFIRMED);
            run(c, "PRAGMA user_version = " + VERSION);
            c.commit();
        } catch (SQLException e) {
            throw DatabaseConnection.fail(e);
        }
    }

    private static void stroke(Connection c, String line, String kind, String enabled, String note) throws SQLException {
        String[] stops = line.split("\\|");
        for (int i = 1; i < stops.length; i++)
            // Skips a stop whose location an administrator has removed or renamed.
            run(c, "INSERT OR IGNORE INTO path_segments(from_code,to_code,kind,enabled,note) SELECT ?,?,?,?,? "
                    + "WHERE EXISTS (SELECT 1 FROM path_nodes WHERE code=?) AND EXISTS (SELECT 1 FROM path_nodes WHERE code=?)",
                    stops[i - 1], stops[i], kind, enabled, note, stops[i - 1], stops[i]);
    }

    private static int count(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getInt(1);
        }
    }

    private static void run(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = DatabaseConnection.prepare(c, sql, args)) {
            p.execute();
        }
    }
}
