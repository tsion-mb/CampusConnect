package campusconnect.data;

import campusconnect.model.*;
import java.util.Arrays;
import java.util.List;

/** Initial SIT data. Sources are the official site (sitedu.info), checked 26 Dec 2026. */
public final class SeedData {
    private SeedData() { }

    private static final String ABOUT = "https://sitedu.info/about";
    private static final String CAMPUS = "https://sitedu.info/about/campus";
    private static final String CAL = "https://sitedu.info/admission/academic-calendar";
    private static final String CONTACT = "https://sitedu.info/contact";
    private static final String DEPT = "https://sitedu.info/academic-discovery/departments";
    private static final String NOTES = "Project team's campus notes (not confirmed by an official source)";

    /**
     * Fills an empty database with the first records.
     * @param db database to use
     */
    public static void seedIfEmpty(DatabaseConnection db) {
        if (db.count("SELECT count(*) FROM institutions") > 0) return;
        db.update("INSERT INTO institutions VALUES(1,?)", "Shaggar Institute of Technology");
        LocationRepository places = new LocationRepository(db);
        InformationRepository info = new InformationRepository(db);

        place(places, "SIT main campus", "Campus", "Shaggar City, on the outskirts of Addis Ababa. The point is the centre of the map embedded on the official site, not a surveyed gate.",
                "Near Koye Feche Square", 8.896585, 38.832603, "SIT", "main gate", "campus", "Shaggar Institute of Technology");
        int library = place(places, "SIT Library", "Study", "Campus library.", "", null, null, "library", "reading room");
        int gym = place(places, "SIT Gym", "Sport", "Listed in the project's campus notes.", "", null, null, "gym", "fitness centre", "sports");
        int dorm = place(places, "SIT Dorm", "Residence", "Student dormitories.", "", null, null, "dorm", "dormitory", "hostel");
        place(places, "Building 05", "Building", "Use of this building has not been recorded yet.", "", null, null, "B05", "block 5");
        place(places, "Building 06", "Building", "Use of this building has not been recorded yet.", "", null, null, "B06", "block 6");
        int dining = place(places, "Dining Hall", "Dining", "Campus dining facility.", "", null, null, "cafeteria", "cafe", "canteen");

        add(info, "Facility", "Library", "library,book,borrow books,read,study,study space,reading room",
                "SIT has a library with room for more than 500 students, with collections and digital resources. Opening hours and borrowing rules are not published yet.", CAMPUS, library);
        add(info, "Facility", "Student dormitories", "dorm,dormitory,accommodation,housing,hostel,sleep,residence,live on campus",
                "SIT dormitories can house more than 800 students.", CAMPUS, dorm);
        add(info, "Facility", "Dining facilities", "dining,food,eat,meal,lunch,dinner,breakfast,hungry,cafeteria,canteen",
                "Campus dining areas serve meals to students and staff, with options for different dietary preferences. Meal times are not published yet.", CAMPUS, dining);
        add(info, "Facility", "Gym", "gym,fitness,exercise,workout,sport",
                "The project's campus notes list a gym at SIT. Its hours and rules have not been recorded.", NOTES, gym);
        add(info, "Facility", "Research laboratories", "laboratory,lab,research,experiment,prototype",
                "The campus has more than 130 research labs across various disciplines.", CAMPUS, null);
        add(info, "Facility", "Academic buildings", "classroom,lecture hall,academic building",
                "Academic buildings hold classrooms and lecture halls. Room-by-room locations have not been recorded yet.", CAMPUS, null);
        add(info, "Facility", "About the campus", "where is sit,campus size,address,location of institute,shaggar city,koye feche",
                "SIT is in Shaggar City near Koye Feche Square, about 5 minutes from AASTU. The campus covers roughly 70 hectares.", ABOUT, null);

        add(info, "Academic", "Departments and programs", "department,program,major,course offered,what can i study at sit,degree",
                "SIT lists six programs: Electrical Engineering, Artificial Intelligence, Mechanical Engineering, Biotechnology, Space Science and Engineering, and Nuclear Engineering.", DEPT, null);
        String[][] programs = {
                {"Electrical Engineering", "electrical engineering,electrical,power engineering"},
                {"Artificial Intelligence", "artificial intelligence,ai,automation,information technology"},
                {"Mechanical Engineering", "mechanical engineering,mechanical,material engineering"},
                {"Biotechnology", "biotechnology,biotech,genetic engineering"},
                {"Space Science and Engineering", "space science,aerospace,satellite,space engineering"},
                {"Nuclear Engineering", "nuclear engineering,nuclear"}};
        for (String[] p : programs)
            add(info, "Academic", p[0], p[1], p[0] + " is one of SIT's six undergraduate programs. See the department pages on the official site for curriculum details.", DEPT, null);
        add(info, "Academic", "Academic calendar", "academic calendar,calendar,quarter,semester,schedule of the year",
                "SIT runs on a quarter system with eleven-week courses; the last week is for exams and papers. Winter 2027 instruction: 18 Jan to 2 Apr. Spring 2027 instruction: 26 Apr to 9 Jul.", CAL, null);
        add(info, "Academic", "Fall 2026 final exams", "final exam,exam,examination,fall final,paper submission,when are finals",
                "Fall 2026: final paper submission is Sunday 27 December 2026; final examinations run 28 December 2026 to 1 January 2027; the quarter ends 3 January 2027.", CAL, null);
        add(info, "Academic", "Winter 2027 quarter", "winter quarter,next quarter,when does class start,winter exam",
                "Winter 2027: begins 16 Jan, instruction 18 Jan to 2 Apr, paper submission 4 Apr, exams 5 to 9 Apr, quarter ends 11 Apr.", CAL, null);
        add(info, "Academic", "Spring 2027 quarter", "spring quarter,spring exam,summer break",
                "Spring 2027: begins 24 Apr, instruction 26 Apr to 9 Jul, paper submission 11 Jul, exams 12 to 16 Jul, quarter ends 18 Jul.", CAL, null);
        add(info, "Academic", "Holidays", "holiday,day off,genna,christmas,timkat,adwa,fasika,easter,eid",
                "2027 holidays: Genna 7 Jan, Timkat 19 Jan, Adwa 2 Mar, Eid al-Fitr 9 Mar (tentative), Siklet 30 Apr, Fasika 2 May, Patriots' Day 5 May, Eid al-Adha 16 May (tentative).", CAL, null);

        add(info, "Student Service", "Contact and office hours", "contact,email,phone,call,office hour,help,support,admission office",
                "Email admission@sitedu.info or call 0996026070. Office hours: Monday to Friday 8:00 AM to 5:00 PM, Saturday 9:00 AM to 1:00 PM.", CONTACT, null);
        add(info, "Student Service", "Admissions and consultation", "admission,apply,application,consultation,advice",
                "Applications and a consultation service are on the official admissions pages at sitedu.info/admission.", "https://sitedu.info/admission", null);
        add(info, "Student Service", "Student portal", "portal,sign in,log in,student account,online account",
                "The SIT portal sign-in page is https://portal.sitedu.info/login.", ABOUT, null);
    }

    private static int place(LocationRepository repo, String name, String category, String description,
                             String landmarks, Double lat, Double lng, String... aliases) {
        List<String> list = Arrays.asList(aliases);
        return repo.save(new CampusLocation(0, name, category, "", description, landmarks, lat, lng, false, list));
    }

    private static void add(InformationRepository repo, String category, String title, String keywords,
                            String answer, String source, Integer location) {
        InformationItem item = InformationItem.of(category, 0, title, keywords, answer, source);
        item.setLocationId(location);
        repo.addInformation(item);
    }
}
