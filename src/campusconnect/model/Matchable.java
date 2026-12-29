package campusconnect.model;

import java.util.List;

/** Anything the chatbot can match a question against (abstraction by interface). */
public interface Matchable {
    /**
     * Returns the record's display title.
     * @return the title
     */
    String getTitle();
    /**
     * Returns the words and phrases that point to this record.
     * @return keywords and aliases
     */
    List<String> searchTerms();
}
