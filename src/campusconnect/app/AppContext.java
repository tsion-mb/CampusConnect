package campusconnect.app;

import campusconnect.data.*;
import campusconnect.service.*;
import java.nio.file.Path;

/** Builds the repositories and services once and shares them. */
public class AppContext {
    /** Database access. */
    public final DatabaseConnection db;
    /** Information records. */
    public final InformationRepository information;
    /** Campus locations. */
    public final LocationRepository locations;
    /** Chat history. */
    public final ConversationRepository conversations;
    /** Route building and directions. */
    public final NavigationService navigation;
    /** Editable content tables. */
    public final ContentRepository content;
    /** User preferences. */
    public final SettingsRepository settings;
    /** Calendar answers. */
    public final CalendarService calendar;
    /** Question answering. */
    public final ChatbotService chatbot;
    /** Administrator operations. */
    public final AdminService admin;

    /**
     * Opens the database, seeds or upgrades it, and builds the services.
     * @param databaseFile databaseFile
     */
    public AppContext(Path databaseFile) {
        DatabaseBackup.beforeUpgrade(databaseFile);
        db = new DatabaseConnection(databaseFile);
        SeedData.seedIfEmpty(db);
        CampusSeed.apply(db);
        ContentSeed.apply(db);
        NetworkSeed.apply(db);
        MapSeed.apply(db);
        content = new ContentRepository(db);
        settings = new SettingsRepository(db);
        calendar = new CalendarService(content);
        information = new InformationRepository(db);
        locations = new LocationRepository(db);
        conversations = new ConversationRepository(db);
        navigation = new NavigationService(db, locations, content);
        chatbot = new ChatbotService(information, locations, conversations, content, navigation, calendar);
        admin = new AdminService(db, information, locations, navigation);
    }
}
