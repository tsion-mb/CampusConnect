package campusconnect.model;

/** Facility record: inherits the common fields and overrides getCategory(). */
public class FacilityInfo extends InformationItem {
    /**
     * Category name stored in the database.
     */
    public static final String CATEGORY = "Facility";

    /**
     * Creates a facility record.
     * @param id database id
     * @param title record title
     * @param keywords comma-separated keywords
     * @param answer answer text
     * @param source where the information came from
     */
    public FacilityInfo(int id, String title, String keywords, String answer, String source) {
        super(id, title, keywords, answer, source);
    }

    @Override public String getCategory() { return CATEGORY; }
}
