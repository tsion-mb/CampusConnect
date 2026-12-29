package campusconnect;

import static org.junit.Assert.*;

import campusconnect.app.AppContext;
import campusconnect.model.*;
import campusconnect.service.AdminService;
import campusconnect.service.ChatbotService;
import campusconnect.service.GeoCalculator;
import campusconnect.service.PathNetwork;
import java.util.List;
import campusconnect.data.ContentRepository;
import campusconnect.i18n.I18n;
import campusconnect.model.Role;
import campusconnect.service.EthiopiaTime;
import campusconnect.service.QuestionSearch;
import java.time.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class CampusConnectTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private AppContext app;

    @Before public void setUp() {
        app = new AppContext(folder.getRoot().toPath().resolve("t.db"));
        I18n.setLanguage("en");
    }

    private static final String ADMIN = "tester", SECRET = "Only-in-tests-42";

    private void login() {
        if (!app.admin.hasAdmin()) app.admin.registerFirstAdmin(ADMIN, SECRET.toCharArray(), SECRET.toCharArray());
        assertTrue(app.admin.login(ADMIN, SECRET.toCharArray()));
    }

    private void expect(String question, String fragment) {
        ChatbotService.Reply r = app.chatbot.getResponse(question);
        assertTrue(question + " -> " + r.text(), r.answered() && r.text().contains(fragment));
    }

    @Test public void libraryWordingVariants() {
        for (String q : new String[]{"Where is the library?", "Where can I borrow books?", "Where can I study?",
                "I want to read some books.", "Is there a library on campus?", "wher is the libary"})
        {
            ChatbotService.Reply r = app.chatbot.getResponse(q);
            assertTrue(q + " -> " + r.text(), r.answered() && r.text().toLowerCase().contains("library")
                    && r.mapUrl().endsWith(":" + place("Library").getId()));
        }
    }

    @Test public void otherTopics() {
        expect("I'm hungry, where can I eat?", "Dining Hall");
        expect("when are the winter finals", "April 5, 2027");
        expect("what departments are there", "six programs");
        expect("phone number of admissions office", "0996026070");
        expect("where is building 5", "Student Dorm Block 05");
    }

    @Test public void unsupportedQuestionsFallBackAndAreLogged() {
        for (String q : new String[]{"What is the wifi password?", "How much is tuition?", "asdfgh"})
            assertFalse(q, app.chatbot.getResponse(q).answered());
        app.chatbot.ask(0, "What is the wifi password?");
        app.chatbot.ask(0, "what is the WIFI password?");
        assertEquals(2, app.conversations.unanswered().get(0).times());
    }

    @Test public void modelsArePolymorphicAndValidated() {
        List<InformationItem> items = List.of(new AcademicInfo(1, "a", "a", "a", "a"),
                new FacilityInfo(2, "b", "b", "b", "b"), new StudentServiceInfo(3, "c", "c", "c", "c"));
        assertEquals(List.of("Academic", "Facility", "Student Service"),
                items.stream().map(InformationItem::getCategory).toList());
        assertThrows(IllegalArgumentException.class, () -> new AcademicInfo(1, " ", "k", "a", "s"));
        assertThrows(IllegalArgumentException.class, () ->
                new CampusLocation(0, "x", "y", "", "", "", null, null, true, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new CampusLocation(0, "x", "y", "", "", "", 99.0, 10.0, false, List.of()));
    }

    @Test public void adminCrudReachesChatbot() {
        InformationItem item = new StudentServiceInfo(0, "Wifi", "wifi,internet", "Ask the IT desk (test).", "test");
        assertThrows(SecurityException.class, () -> app.admin.addInformation(item));
        login();
        int id = app.admin.addInformation(item);
        expect("how do I get wifi", "IT desk");
        item.setAnswer("Changed answer");
        assertTrue(app.admin.updateInformation(id, item));
        assertEquals("Changed answer", app.information.findById(id).orElseThrow().getAnswer());
        assertThrows(RuntimeException.class, () -> app.admin.addInformation(
                new StudentServiceInfo(0, "WIFI", "x", "y", "z")));
        assertTrue(app.admin.deleteInformation(id));
        assertTrue(app.information.findById(id).isEmpty());
    }

    @Test public void locationSaveSearchVerifyDelete() {
        login();
        int id = app.admin.saveLocation(new CampusLocation(0, "Test Hall", "Building", "Biotechnology", "d", "",
                8.9, 38.8, true, List.of("the hall")));
        assertEquals(id, app.chatbot.searchLocations("the hall").get(0).getId());
        assertEquals(id, app.chatbot.searchLocations("biotechnology").get(0).getId());
        CampusLocation saved = app.locations.findById(id).orElseThrow();
        assertTrue(saved.isVerified() && saved.getLatitude() == 8.9);
        assertTrue(app.admin.deleteLocation(id));
        assertEquals("Library", app.chatbot.searchLocations("reading room").get(0).getName());
    }

    @Test public void conversationsPersistAcrossRestart() {
        int id = app.chatbot.ask(0, "Where is the library?");
        app.chatbot.ask(id, "O'Brien; DROP TABLE messages;--");
        AppContext again = new AppContext(folder.getRoot().toPath().resolve("t.db"));
        assertEquals(4, again.conversations.messages(id).size());
        again.conversations.delete(id);
        assertTrue(again.conversations.messages(id).isEmpty());
    }

    private CampusLocation place(String name) {
        return app.locations.findAll().stream().filter(l -> l.getName().equals(name)).findFirst().orElseThrow();
    }

    @Test public void haversineAndWalkingTime() {
        GeoPoint gate = new GeoPoint(8.901429, 38.820501), library = new GeoPoint(8.901177, 38.821728);
        assertEquals(137.5, GeoCalculator.distance(gate, library), 1.0);
        assertEquals(0, GeoCalculator.distance(gate, gate), 1e-9);
        assertEquals(2, GeoCalculator.minutes(120, 1.0), 1e-9);
    }

    @Test public void chatbotRecognisesDestinations() {
        String[][] cases = {{"How can I get to the gym?", "Gym"}, {"Where is the library?", "Library"},
                {"How do I get to the dining hall?", "Dining Hall"}, {"How can I get to the computer lab?", "Computer Lab Building"},
                {"Where is the football field?", "Football Field"}, {"How do I get to the clinic?", "Clinic"},
                {"How can I reach Student Dorm Block 05?", "Student Dorm Block 05"},
                {"How do I get from the library to the gym?", "Gym"}};
        for (String[] c : cases) {
            ChatbotService.Reply r = app.chatbot.getResponse(c[0]);
            assertTrue(c[0] + r.text(), r.text().contains("Destination: " + c[1] + "**"));
            assertTrue(c[0], r.mapUrl().endsWith(":" + place(c[1]).getId()));
        }
        assertTrue(app.chatbot.getResponse("where is the lab").text().startsWith("Which one"));
        assertTrue(app.chatbot.getResponse("how do I get to the moon").text().startsWith("Which place"));
    }

    @Test public void greetingUsesEthiopianTime() {
        java.util.TimeZone old = java.util.TimeZone.getDefault();
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Los_Angeles"));
        try {
            String[][] cases = {{"2026-12-27T03:00:00Z", "Good morning"}, {"2026-12-27T10:00:00Z", "Good afternoon"},
                    {"2026-12-27T15:00:00Z", "Good evening"}};
            for (String[] c : cases)
                assertEquals(c[1], EthiopiaTime.greeting(Clock.fixed(Instant.parse(c[0]), ZoneOffset.UTC)));
        } finally {
            java.util.TimeZone.setDefault(old);
        }
    }

    @Test public void searchMatchesAnywhere() {
        assertTrue(QuestionSearch.matches("EXAMINATION", "When are final examinations?"));
        assertTrue(QuestionSearch.matches("quarter", "When does the current quarter begin?"));
        assertTrue(QuestionSearch.matches("dead subm", "When is the final paper submission deadline?"));
        assertFalse(QuestionSearch.matches("library", "When do classes end?"));
    }

    @Test public void everySavedQuestionHasAnAnswer() {
        for (var q : app.content.all(ContentRepository.Table.QUESTIONS)) {
            ChatbotService.Reply r = app.chatbot.getResponse(q.get("text"));
            assertTrue(q.get("text") + " -> " + r.text(), r.answered() && !r.text().startsWith("Which place"));
        }
    }

    @Test public void predictableQuestions() {
        expect("What is your name?", "I'm CampusConnect");
        expect("what can you do", "campus directions");
        expect("Hi", "Welcome to CampusConnect");
        expect("Thank you!", "welcome");
        expect("Who created you?", "Group 4");
        expect("What is CampusConnect?", "navigation assistant");
        expect("Where are you based?", "Shaggar City");
        expect("What information can I find here?", "academic calendar");
    }

    @Test public void eatingFlow() {
        ChatbotService.Reply ask = app.chatbot.getResponse("Where can I eat?");
        assertEquals("eat:", ask.mapUrl());
        ChatbotService.Reply hall = app.chatbot.getResponse("dining hall");
        for (String part : new String[]{"7:15 AM – 8:30 AM", "12:00 PM – 1:30 PM", "6:00 PM – 7:30 PM", "ID badge"})
            assertTrue(part, hall.text().contains(part));
        ChatbotService.Reply lounge = app.chatbot.getResponse("lounge");
        assertTrue(lounge.mapUrl().endsWith(":" + place("Lounge").getId()));
        assertFalse(lounge.text().contains("7:15"));
        expect("When does the lounge open?", "not been recorded");
        int c = app.chatbot.ask(0, "Where can I eat?");
        app.chatbot.ask(c, "2");
        assertTrue(app.conversations.messages(c).get(3).text().contains("Breakfast"));
    }

    @Test public void calendarAnswers() {
        LocalDate day = LocalDate.of(2026, 12, 27);
        String[][] cases = {{"When does the current quarter begin?", "October 5, 2026"}, {"When do classes end?", "December 25, 2026"},
                {"When are final examinations?", "December 28, 2026"}, {"When is the paper submission deadline?", "December 27, 2026"},
                {"When does the next quarter begin?", "January 16, 2027"}, {"spring quarter exam dates", "July 12, 2027"},
                {"When is Fasika?", "May 2, 2027"}, {"When is Eid al-Adha?", "Tentative"}, {"when does admission close", "September 6, 2026"}};
        for (String[] c : cases) {
            String answer = app.calendar.answer(c[0], day).orElse("");
            assertTrue(c[0] + " -> " + answer, answer.contains(c[1]));
        }
        assertTrue(app.calendar.answer("How are exams graded?", day).isEmpty());
    }

    @Test public void adminContentIsValidatedAndUsed() {
        var meal = app.content.all(ContentRepository.Table.MEALS).get(0);
        var values = new java.util.HashMap<>(meal.values());
        values.put("start_time", "07:00");
        assertThrows(SecurityException.class, () -> app.admin.saveContent(ContentRepository.Table.MEALS, meal.id(), values));
        login();
        app.admin.saveContent(ContentRepository.Table.MEALS, meal.id(), values);
        expect("when is breakfast served", "7:00 AM");
        values.put("start_time", "7am");
        assertThrows(IllegalArgumentException.class, () -> app.admin.saveContent(ContentRepository.Table.MEALS, meal.id(), values));
    }

    @Test public void amharicAndSavedSettings() {
        app.settings.put("ui.lang", "am");
        assertEquals("am", new AppContext(folder.getRoot().toPath().resolve("t.db")).settings.get("ui.lang", "en"));
        I18n.setLanguage("am");
        assertTrue(app.chatbot.getResponse("ሰላም").text().startsWith("ሰላም"));
        assertTrue(app.chatbot.getResponse("ቤተ መጻሕፍት የት ነው?").text().contains("ቤተ መጻሕፍት"));
        assertTrue(app.chatbot.getResponse("How many research labs are there?").text().contains("አልተተረጎመም"));
        I18n.setLanguage("en");
    }

    @Test public void translationFilesHaveTheSameKeys() throws Exception {
        java.util.Properties en = new java.util.Properties(), am = new java.util.Properties();
        try (var a = getClass().getResourceAsStream("/i18n/messages_en.properties");
             var b = getClass().getResourceAsStream("/i18n/messages_am.properties")) {
            en.load(a);
            am.load(b);
        }
        assertEquals(en.keySet(), am.keySet());
    }


    private Route walk(String from, String to) {
        return app.navigation.route(place(from).getId(), place(to).getId()).orElseThrow();
    }

    @Test public void coordinatesAreExactAndRestartAddsNothing() {
        AppContext again = new AppContext(folder.getRoot().toPath().resolve("t.db"));
        assertEquals(18, again.locations.findAll().size());
        assertEquals(8.900866, place("Administration Building Gate").getLatitude(), 0);
        assertEquals(38.824260, place("Back Gate").getLongitude(), 0);
        assertEquals(8.901429, place("Main Gate").getLatitude(), 0);
        assertEquals(1, app.db.count("SELECT count(*) FROM campus_maps"));
        assertEquals(2, app.db.count("SELECT count(*) FROM path_segments WHERE enabled='no'"));
    }

    @Test public void routesFollowTheNetwork() {
        Route gym = walk("Main Gate", "Gym");
        assertTrue(gym.routeMetres() > gym.straightMetres());
        assertTrue(gym.steps().stream().anyMatch(step -> step.turn().equals("left")));
        
        Route admin = walk("Administration Building Gate", "Library");
        assertTrue(admin.path().size() > 6 && admin.routeMetres() > admin.straightMetres());
        assertEquals(walk("Library", "Gym").routeMetres(), walk("Gym", "Library").routeMetres(), 0.01);
        for (var l : app.locations.findAll())
            if (!l.getName().equals("Main Gate") && !l.getName().equals("Back Gate")) walk("Main Gate", l.getName());
    }

    @Test public void unconfirmedBackGateHasNoRouteUntilEnabled() {
        int gate = place("Main Gate").getId(), back = place("Back Gate").getId();
        assertTrue(app.navigation.route(gate, back).isEmpty());
        assertTrue(app.chatbot.getResponse("How do I get to the back gate?").text().contains("not currently available") || app.chatbot.getResponse("from the library how do I get to the back gate?")
                .text().contains("not currently available"));
        var link = app.content.all(ContentRepository.Table.PATHS).stream()
                .filter(p -> p.get("to_code").equals("Back Gate")).findFirst().orElseThrow();
        var values = new java.util.HashMap<>(link.values());
        values.put("enabled", "yes");
        login();
        app.admin.saveContent(ContentRepository.Table.PATHS, link.id(), values);
        assertTrue(app.navigation.route(gate, back).isPresent());
    }

    @Test public void unconnectedPlacesAreNotJoined() {
        var nodes = java.util.Map.of("a", new GeoPoint(8.9, 38.8), "b", new GeoPoint(8.901, 38.8));
        assertTrue(new PathNetwork(nodes, List.of()).shortest("a", "b").isEmpty());
    }

    @Test public void gatesAreDistinctFromTheOffice() {
        assertTrue(app.chatbot.getResponse("where is the gate").text().startsWith("Which one"));
        expect("where is the administration building gate", "Administration Building Gate**");
        expect("where is the administration office", "Administration Office**");
    }

    @Test public void studentsCannotAdministerAndNoDefaultAccountExists() {
        assertFalse(app.admin.hasAdmin());
        assertEquals(Role.STUDENT, app.admin.role());
        assertFalse(app.admin.login("admin", "SIT-Demo-2026".toCharArray()));
        assertThrows(SecurityException.class, () -> app.admin.deleteInformation(1));
        assertThrows(SecurityException.class, () -> app.admin.deleteLocation(1));
        assertThrows(SecurityException.class, () -> app.admin.dismissQuestion(1));
        assertThrows(SecurityException.class, () -> app.admin.setWalkingSpeed(1.2));
        login();
        assertEquals(Role.ADMIN, app.admin.role());
        assertEquals(0, app.db.count("SELECT count(*) FROM admin_users WHERE password_hash=?", SECRET));
        app.admin.logout();
        assertThrows(SecurityException.class, () -> app.admin.deleteInformation(1));
        assertThrows(SecurityException.class, () -> app.admin.createAdmin("second", "password123".toCharArray()));
    }

    // ---- first-time administrator setup

    private AppContext reopen() { return new AppContext(folder.getRoot().toPath().resolve("t.db")); }

    @Test public void firstAdminRegistrationIsValidatedPersistedAndOnlyOnce() {
        char[] good = SECRET.toCharArray();
        assertThrows(IllegalArgumentException.class, () -> app.admin.registerFirstAdmin(" ", good, good));
        assertThrows(IllegalArgumentException.class, () -> app.admin.registerFirstAdmin("a", "short".toCharArray(), "short".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> app.admin.registerFirstAdmin("a", good, "Different-123".toCharArray()));
        assertFalse(app.admin.hasAdmin());
        app.admin.registerFirstAdmin(ADMIN, good, good);
        assertEquals(Role.STUDENT, app.admin.role());
        AppContext again = reopen();
        assertTrue(again.admin.hasAdmin());
        assertThrows(IllegalStateException.class, () -> again.admin.registerFirstAdmin("intruder", good, good));
        assertThrows(SecurityException.class, () -> again.admin.createAdmin("intruder", good));
        assertFalse(again.admin.login(ADMIN, "wrong-password".toCharArray()));
        assertFalse(again.admin.login("nobody", good));
        assertTrue(again.admin.login(ADMIN, SECRET.toCharArray()));
        assertEquals(1, again.db.count("SELECT count(*) FROM admin_users"));
    }

    @Test public void simultaneousRegistrationsCreateOneAccount() throws Exception {
        AppContext[] copies = {app, reopen(), reopen(), reopen()};
        var pool = java.util.concurrent.Executors.newFixedThreadPool(copies.length);
        var go = new java.util.concurrent.CountDownLatch(1);
        List<java.util.concurrent.Future<Boolean>> results = new java.util.ArrayList<>();
        for (int i = 0; i < copies.length; i++) {
            int n = i;
            results.add(pool.submit(() -> {
                go.await();
                try {
                    copies[n].admin.registerFirstAdmin("admin" + n, SECRET.toCharArray(), SECRET.toCharArray());
                    return true;
                } catch (IllegalStateException e) {
                    return false;
                }
            }));
        }
        go.countDown();
        int winners = 0;
        for (var r : results) if (r.get()) winners++;
        pool.shutdown();
        assertEquals(1, winners);
        assertEquals(1, app.db.count("SELECT count(*) FROM admin_users"));
    }

    // ---- academics

    @Test public void everyDepartmentHasItsNamedProgram() {
        var departments = app.content.all(ContentRepository.Table.DEPARTMENTS);
        assertEquals(6, departments.size());
        for (var d : departments)
            assertEquals(d.get("name"), 1, app.information.getAllInformation().stream()
                    .filter(i -> i.getCategory().equals("Academic") && i.getTitle().equals(d.get("name"))).count());
    }

    // ---- location-based navigation

    private String linkFor(String from, String to) { return "nav:" + place(from).getId() + ":" + place(to).getId(); }

    @Test public void requestedRoutesStartWhereTheStudentIs() {
        String[][] cases = {
                {"I am at Student Dorm Block 05, how do I get to the library?", "Student Dorm Block 05", "Library"},
                {"How do I get from dorm block 06 to the gym?", "Student Dorm Block 06", "Gym"},
                {"I'm at the dining hall. Directions to the clinic please", "Dining Hall", "Clinic"},
                {"from the main gate to the lecture hall", "Main Gate", "Lecture Hall"},
                {"library to administration office", "Library", "Administration Office"},
                {"Take me to the administration office from the library", "Library", "Administration Office"},
                {"I'm at the administration building gate, where is the library?", "Administration Building Gate", "Library"},
                {"how do i get to the clinic from the admin office", "Administration Office", "Clinic"}};
        for (String[] c : cases) {
            ChatbotService.Reply r = app.chatbot.getResponse(c[0]);
            assertEquals(c[0] + " -> " + r.text(), linkFor(c[1], c[2]), r.mapUrl());
            assertTrue(c[0], r.text().contains("Starting point: " + c[1] + "\n"));
            Route way = walk(c[1], c[2]);
            assertTrue(c[0], way.routeMetres() >= way.straightMetres());
        }
    }

    private String last(int conversation) {
        var m = app.conversations.messages(conversation);
        return m.get(m.size() - 1).mapUrl();
    }

    @Test public void asksForTheStartAndFollowsChanges() {
        int c = app.chatbot.ask(0, "How do I get to the library?");
        assertEquals("ask:" + place("Library").getId(), last(c));
        app.chatbot.ask(c, "dorm 05");
        assertEquals(linkFor("Student Dorm Block 05", "Library"), last(c));
        app.chatbot.ask(c, "How do I get to the clinic?");
        assertEquals(linkFor("Student Dorm Block 05", "Clinic"), last(c));
        app.chatbot.ask(c, "Actually I'm at the gym now");
        assertEquals(linkFor("Gym", "Clinic"), last(c));
        app.chatbot.ask(c, "I am at the moon");
        assertEquals("ask:" + place("Clinic").getId(), last(c));
        app.chatbot.chooseStart(c, place("Dining Hall").getId(), place("Clinic").getId());
        assertEquals(linkFor("Dining Hall", "Clinic"), last(c));
    }

    @Test public void locationIsNotCarriedIntoOtherConversationsOrRestarts() {
        int c = app.chatbot.ask(0, "I am at the gym");
        app.chatbot.ask(c, "where is the clinic");
        assertEquals(linkFor("Gym", "Clinic"), last(c));
        int other = app.chatbot.ask(0, "where is the clinic");
        assertEquals("ask:" + place("Clinic").getId(), last(other));
        AppContext again = reopen();
        again.chatbot.ask(c, "where is the clinic");
        assertEquals("ask:" + place("Clinic").getId(), last(c));
    }

    @Test public void answeringWhichOneContinuesTheDirections() {
        int c = app.chatbot.ask(0, "I am at the gym");
        app.chatbot.ask(c, "how do I get to the lab");
        app.chatbot.ask(c, "computer lab");
        assertEquals(linkFor("Gym", "Computer Lab Building"), last(c));
    }

    @Test public void ambiguousStartIsNotGuessed() {
        ChatbotService.Reply r = app.chatbot.getResponse("I'm in the dorm, how do I get to the library?");
        assertEquals("ask:" + place("Library").getId(), r.mapUrl());
        ChatbotService.Reply info = app.chatbot.getResponse("what can I borrow from the library");
        assertTrue(info.mapUrl() == null || info.mapUrl().startsWith("nav:0:"));
    }

    @Test public void everyPlaceExceptBackGateIsConnectedToEveryOther() {
        var all = app.locations.findAll().stream().filter(l -> !l.getName().equals("Back Gate")).toList();
        for (var a : all)
            for (var b : all)
                if (a.getId() != b.getId())
                    assertTrue(a.getName() + " > " + b.getName(), app.navigation.route(a.getId(), b.getId()).isPresent());
    }

    // ---- upgrading an existing database

    @Test public void upgradeBacksUpAndKeepsEveryRecord() throws Exception {
        java.nio.file.Path file = folder.getRoot().toPath().resolve("t.db");
        login();
        app.chatbot.ask(0, "Where is the library?");
        app.chatbot.ask(0, "What is the wifi password?");
        // Put the database back into the previous version's state, with an admin's own path added.
        app.db.update("INSERT INTO path_segments(from_code,to_code,kind,note) VALUES('Gym','Library','path','added by hand')");
        app.db.update("PRAGMA user_version = 4");
        String[] tables = {"locations", "location_aliases", "information", "departments", "questions", "calendar_events",
                "meal_times", "contacts", "admin_users", "conversations", "messages", "unanswered_questions", "settings"};
        java.util.Map<String, List<String>> before = new java.util.HashMap<>();
        for (String t : tables) before.put(t, dump(file, t));
        AppContext upgraded = reopen();
        reopen();
        for (String t : tables) assertEquals(t, before.get(t), dump(file, t));
        assertEquals(5, upgraded.db.count("PRAGMA user_version"));
        assertEquals(1, upgraded.db.count("SELECT count(*) FROM path_segments WHERE note='added by hand'"));
        assertTrue(upgraded.admin.login(ADMIN, SECRET.toCharArray()));
        try (var backups = java.nio.file.Files.list(file.getParent().resolve("backups"))) {
            assertEquals(1, backups.count());
        }
    }

    private static List<String> dump(java.nio.file.Path db, String table) throws Exception {
        List<String> rows = new java.util.ArrayList<>();
        try (var c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + db);
             var r = c.createStatement().executeQuery("SELECT * FROM " + table + " ORDER BY 1,2")) {
            int n = r.getMetaData().getColumnCount();
            while (r.next()) {
                StringBuilder row = new StringBuilder();
                for (int i = 1; i <= n; i++) row.append(r.getString(i)).append('|');
                rows.add(row.toString());
            }
        }
        return rows;
    }
}
