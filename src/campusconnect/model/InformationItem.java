package campusconnect.model;

import java.util.ArrayList;
import java.util.List;

/** Abstract parent of all information records. Fields are private and validated. */
public abstract class InformationItem implements Matchable {
    private int id;
    private String title, keywords, answer, source;
    private Integer locationId;

    protected InformationItem(int id, String title, String keywords, String answer, String source) {
        this.id = id;
        setTitle(title);
        setKeywords(keywords);
        setAnswer(answer);
        setSource(source);
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required.");
        return value.trim();
    }

    /**
     * Returns the database id.
     * @return the id, 0 before saving
     */
    public int getId() { return id; }
    /**
     * Sets the database id.
     * @param id database id
     */
    public void setId(int id) { this.id = id; }
    /**
     * Sets the title.
     */
    @Override public String getTitle() { return title; }
    public void setTitle(String t) { title = required(t, "Title"); }
    /**
     * Returns the comma-separated keywords.
     * @return the keywords
     */
    public String getKeywords() { return keywords; }
    /**
     * Sets the keywords.
     * @param k k
     */
    public void setKeywords(String k) { keywords = required(k, "Keywords"); }
    /**
     * Returns the answer shown to students.
     * @return the answer
     */
    public String getAnswer() { return answer; }
    /**
     * Sets the answer.
     * @param a a
     */
    public void setAnswer(String a) { answer = required(a, "Answer"); }
    /**
     * Returns where the information came from.
     * @return the source
     */
    public String getSource() { return source; }
    /**
     * Sets the source.
     * @param s s
     */
    public void setSource(String s) { source = required(s, "Source"); }
    /**
     * Returns the linked campus location.
     * @return the location id, or null
     */
    public Integer getLocationId() { return locationId; }
    /**
     * Links the record to a campus location, or unlinks it with null.
     * @param id database id
     */
    public void setLocationId(Integer id) { locationId = id; }

    @Override public List<String> searchTerms() {
        List<String> terms = new ArrayList<>();
        for (String k : keywords.split(",")) if (!k.isBlank()) terms.add(k.trim());
        return terms;
    }

    /**
     * Names the kind of record; each subclass supplies its own.
     * @return the category
     */
    public abstract String getCategory();

    /**
     * Rebuilds the subclass that matches a stored category.
     * @param category category name
     * @param id database id
     * @param title record title
     * @param keywords comma-separated keywords
     * @param answer answer text
     * @param source where the information came from
     * @return the new record
     */
    public static InformationItem of(String category, int id, String title, String keywords,
                                     String answer, String source) {
        switch (category) {
            case AcademicInfo.CATEGORY: return new AcademicInfo(id, title, keywords, answer, source);
            case FacilityInfo.CATEGORY: return new FacilityInfo(id, title, keywords, answer, source);
            case StudentServiceInfo.CATEGORY: return new StudentServiceInfo(id, title, keywords, answer, source);
            default: throw new IllegalArgumentException("Unknown category: " + category);
        }
    }
}
