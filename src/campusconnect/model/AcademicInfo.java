package campusconnect.model;

/** Academic record: inherits the common fields and overrides getCategory(). */
public class AcademicInfo extends InformationItem {
    /**
     * Category name stored in the database.
     */
    public static final String CATEGORY = "Academic";

    /**
     * Creates an academic record.
     * @param id database id
     * @param title record title
     * @param keywords comma-separated keywords
     * @param answer answer text
     * @param source where the information came from
     */
    public AcademicInfo(int id, String title, String keywords, String answer, String source) {
        super(id, title, keywords, answer, source);
    }

    @Override public String getCategory() { return CATEGORY; }
}
