package model;

/**
 * Abstract parent class for all campus information records.
 * Contains the common fields and methods shared by its subclasses.
 *
 * @author CampusConnect Team
 */
public abstract class InformationItem {

    private int id;
    private String title;
    private String keywords;
    private String answer;
    private String source;

    // Constructor
    public InformationItem(int id, String title, String keywords,
                           String answer, String source) {

        this.id = id;
        this.title = title;
        this.keywords = keywords;
        this.answer = answer;
        this.source = source;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getKeywords() {
        return keywords;
    }

    public String getAnswer() {
        return answer;
    }

    public String getSource() {
        return source;
    }

    // Setters
    public void setId(int id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public void setSource(String source) {
        this.source = source;
    }

    // Abstract method
    public abstract String getCategory();
}
