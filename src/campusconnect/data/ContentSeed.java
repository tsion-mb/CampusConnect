package campusconnect.data;

import campusconnect.data.ContentRepository.Table;
import campusconnect.model.*;
import java.util.*;

/** Version 3 content: calendar, meal times, question bank, departments and contacts. Runs once. */
public final class ContentSeed {
    private ContentSeed() { }

    /**
     * Creates this object from database to upgrade; does nothing if already at version 3.
     *
     * @param db database to upgrade; does nothing if already at version 3
     */
    public static void apply(DatabaseConnection db) {
        if (db.count("PRAGMA user_version") >= 3) return;
        if (db.count("SELECT count(*) FROM pragma_table_info('information') WHERE name='answer_am'") == 0) {
            db.update("ALTER TABLE information ADD COLUMN title_am TEXT NOT NULL DEFAULT ''");
            db.update("ALTER TABLE information ADD COLUMN answer_am TEXT NOT NULL DEFAULT ''");
        }
        ContentRepository repo = new ContentRepository(db);
        calendar(repo);
        for (String m : new String[]{"Breakfast 07:15 08:30", "Lunch 12:00 13:30", "Dinner 18:00 19:30"}) {
            String[] p = m.split(" ");
            add(repo, Table.MEALS, p[0], p[1], p[2]);
        }
        for (String[] q : QUESTIONS) add(repo, Table.QUESTIONS, q);
        String source = "https://sitedu.info/academic-discovery/departments";
        String[][] departments = {
                {"ee", "Electrical Engineering", "Explore the fundamentals of electrical systems, power generation and distribution networks."},
                {"ai", "Artificial Intelligence", "Build intelligent systems with modern computing, machine learning and AI-driven automation."},
                {"me", "Mechanical Engineering", "Study the design, manufacturing and maintenance of mechanical systems."},
                {"bio", "Biotechnology", "Discover the intersection of biology and technology in modern scientific applications."},
                {"space", "Space Science and Engineering", "Venture into space exploration, satellite technology and astronomical studies."},
                {"nuc", "Nuclear Engineering", "Advancing education and innovation in nuclear science and engineering for a sustainable energy future."}};
        for (String[] d : departments) add(repo, Table.DEPARTMENTS, d[0], d[1], d[2], source);

        String office = String.valueOf(id(db, "Admin Office"));
        add(repo, Table.CONTACTS, "admissions", "Admissions Office", "Admission questions. Office hours: Mon–Fri 8:00 AM – 5:00 PM, Saturday 9:00 AM – 1:00 PM.",
                "admission@sitedu.info", "0996026070", "https://sitedu.info/admission", "");
        add(repo, Table.CONTACTS, "consult", "Consultation Service", "Admission consultation on the official website.",
                "", "", "https://sitedu.info/admission/consultation", "");
        add(repo, Table.CONTACTS, "portal", "Student Portal", "Sign in to the SIT portal.", "", "", "https://portal.sitedu.info/login", "");
        add(repo, Table.CONTACTS, "adminoffice", "Administration Office", "On campus. No phone or email has been recorded for this office.",
                "", "", "", office.equals("0") ? "" : office);

        // Dates, meal times and contacts now live in their own tables, so the old copies go.
        for (String title : new String[]{"Academic calendar", "Fall 2026 final exams", "Winter 2027 quarter",
                "Spring 2027 quarter", "Holidays", "Dining facilities", "Contact and office hours", "Admissions and consultation", "Student portal"})
            db.update("DELETE FROM information WHERE title=?", title);
        InformationRepository info = new InformationRepository(db);
        String apply = "https://sitedu.info/admission/application";
        info.addInformation(new AcademicInfo(0, "How to apply", "how to apply,apply,application,register,registration,admission steps",
                "Apply in the SIT application portal: complete the application, upload your documents, review and submit, then track your status.", apply));
        info.addInformation(new AcademicInfo(0, "Admission requirements", "admission requirements,requirement,eligibility,who can apply",
                "Listed requirements: 90%+ Grade 11 and 12 average, 95th percentile in the Grade 12 national exam, a minimum SIT exam score if applicable, community engagement, a 500–750 word essay and one recommendation. A portfolio is optional.", apply));
        info.addInformation(new AcademicInfo(0, "Application documents", "application documents,upload,transcript,what documents",
                "Upload transcripts, identification and any additional required materials in the application portal.", apply));

        db.update("INSERT OR IGNORE INTO settings VALUES('lounge_id',?)", String.valueOf(id(db, "Lounge")));
        db.update("INSERT OR IGNORE INTO settings VALUES('dining_id',?)", String.valueOf(id(db, "Dining Hall")));
        LocationRepository places = new LocationRepository(db);
        String[][] amharic = {{"Main Gate", "ዋና በር"}, {"Library", "ቤተ መጻሕፍት"}, {"Gym", "ጂም"}, {"Dining Hall", "መመገቢያ አዳራሽ"},
                {"Lounge", "ላውንጅ"}, {"Clinic", "ክሊኒክ"}, {"Laundry", "ልብስ ማጠቢያ"}, {"Admin Office", "አስተዳደር ቢሮ"}, {"Football Field", "ኳስ ሜዳ"}};
        for (String[] a : amharic) {
            int i = id(db, a[0]);
            if (i != 0) db.update("INSERT OR IGNORE INTO location_aliases VALUES(?,?)", i, a[1]);
        }
        db.update("PRAGMA user_version = 3");
    }

    private static int id(DatabaseConnection db, String place) {
        return db.query("SELECT id FROM locations WHERE name=?", r -> r.getInt(1), place).stream().findFirst().orElse(0);
    }

    private static void add(ContentRepository repo, Table t, String... values) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < values.length; i++) map.put(t.columns.get(i), values[i]);
        repo.save(t, 0, map);
    }

    private static void calendar(ContentRepository repo) {
        String[] rows = {
                "admission admission_opening 2026-07-01", "admission admission_closing 2026-09-06",
                "fall2026 quarter_begins 2026-10-05", "fall2026 instruction_begins 2026-10-05", "fall2026 instruction_ends 2026-12-25",
                "fall2026 paper 2026-12-27", "fall2026 exams 2026-12-28 2027-01-01", "fall2026 quarter_ends 2027-01-03",
                "winter2027 quarter_begins 2027-01-16", "winter2027 instruction_begins 2027-01-18", "winter2027 instruction_ends 2027-04-02",
                "winter2027 paper 2027-04-04", "winter2027 exams 2027-04-05 2027-04-09", "winter2027 quarter_ends 2027-04-11",
                "spring2027 quarter_begins 2027-04-24", "spring2027 instruction_begins 2027-04-26", "spring2027 instruction_ends 2027-07-09",
                "spring2027 paper 2027-07-11", "spring2027 exams 2027-07-12 2027-07-16", "spring2027 quarter_ends 2027-07-18",
                "holiday genna 2027-01-07", "holiday timkat 2027-01-19", "holiday adwa 2027-03-02", "holiday fitr 2027-03-09 tentative",
                "holiday siklet 2027-04-30", "holiday fasika 2027-05-02", "holiday patriots 2027-05-05", "holiday adha 2027-05-16 tentative"};
        for (String row : rows) {
            String[] p = row.split(" ");
            boolean tentative = p[p.length - 1].equals("tentative");
            String end = p.length > 3 && !tentative ? p[3] : p[2];
            String title = campusconnect.i18n.I18n.t((p[0].equals("holiday") ? "holiday." : "event.") + p[1]);
            add(repo, Table.CALENDAR, p[0], p[1], title, p[2], end, tentative ? "yes" : "no");
        }
    }

    private static final String[][] QUESTIONS = {
            {"calendar", "When does the current quarter begin?", "የአሁኑ ሩብ ዓመት መቼ ይጀምራል?"},
            {"calendar", "When do classes end?", "ትምህርት መቼ ያበቃል?"},
            {"calendar", "When are final examinations?", "የማጠቃለያ ፈተና መቼ ነው?"},
            {"calendar", "When is the final paper submission deadline?", "የመጨረሻ ጽሑፍ ማስረከቢያ ቀን መቼ ነው?"},
            {"calendar", "When does the next quarter begin?", "ቀጣዩ ሩብ ዓመት መቼ ይጀምራል?"},
            {"calendar", "Which holidays are observed?", "የትኞቹ በዓላት ይከበራሉ?"},
            {"registration", "How do I apply?", "እንዴት ማመልከት እችላለሁ?"},
            {"registration", "What are the admission requirements?", "የቅበላ መስፈርቶች ምንድን ናቸው?"},
            {"registration", "What documents do I upload?", "ምን ሰነዶች ማስገባት አለብኝ?"},
            {"registration", "When does admission close?", "ማመልከቻ መቼ ይዘጋል?"},
            {"programs", "What programs does SIT offer?", "SIT ምን ፕሮግራሞችን ይሰጣል?"},
            {"programs", "Is there an Artificial Intelligence program?", "የሰው ሠራሽ አስተውሎት ፕሮግራም አለ?"},
            {"programs", "Is there a Biotechnology program?", "የባዮቴክኖሎጂ ፕሮግራም አለ?"},
            {"programs", "Is there a Nuclear Engineering program?", "የኒውክሌር ምህንድስና ፕሮግራም አለ?"},
            {"navigation", "Where is the library?", "ቤተ መጻሕፍት የት ነው?"},
            {"navigation", "How can I get to the clinic?", "ወደ ክሊኒክ እንዴት እሄዳለሁ?"},
            {"navigation", "Where is the gym?", "ጂም የት ነው?"},
            {"navigation", "Where is the administration office?", "አስተዳደር ቢሮ የት ነው?"},
            {"navigation", "Where is the football field?", "ኳስ ሜዳ የት ነው?"},
            {"services", "How do I contact admissions?", "የቅበላ ቢሮን እንዴት ማግኘት እችላለሁ?"},
            {"services", "What is the admissions phone number?", "የቅበላ ቢሮ ስልክ ቁጥር ስንት ነው?"},
            {"services", "How do I sign in to the student portal?", "የተማሪ ፖርታል እንዴት እገባለሁ?"},
            {"facilities", "Where can I eat?", "የት መመገብ እችላለሁ?"},
            {"facilities", "When is breakfast served?", "ቁርስ መቼ ይቀርባል?"},
            {"facilities", "Where can I borrow a book?", "መጽሐፍ የት መዋስ እችላለሁ?"},
            {"facilities", "How many research labs are there?", "ስንት የምርምር ላቦራቶሪዎች አሉ?"},
            {"facilities", "Where can I do my laundry?", "ልብስ የት ማጠብ እችላለሁ?"},
            {"exams", "When are the winter quarter final examinations?", "የክረምት (winter) ሩብ ዓመት ፈተና መቼ ነው?"},
            {"exams", "When are the spring quarter final examinations?", "የጸደይ (spring) ሩብ ዓመት ፈተና መቼ ነው?"},
            {"exams", "When is the fall quarter paper submission?", "የበልግ (fall) ጽሑፍ ማስረከቢያ መቼ ነው?"}};
}
