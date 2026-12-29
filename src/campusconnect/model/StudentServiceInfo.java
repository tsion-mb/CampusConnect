package campusconnect.model;

/** Student Service record: inherits the common fields and overrides getCategory(). */
public class StudentServiceInfo extends InformationItem {
    /**
     * Category name stored in the database.
     */
    public static final String CATEGORY = "Student Service";

    /**
     * Creates a student service record.
     * @param id database id
     * @param title record title
     * @param keywords comma-separated keywords
     * @param answer answer text
     * @param source where the information came from
     */
    public StudentServiceInfo(int id, String title, String keywords, String answer, String source) {
        super(id, title, keywords, answer, source);
    }

    @Override public String getCategory() { return CATEGORY; }
}
