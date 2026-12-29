package campusconnect.service;

import campusconnect.model.CampusLocation;
import java.util.*;
import java.util.regex.Pattern;

/** Works out which place a sentence names. The longest matching name wins; ties are ambiguous. */
public final class DestinationResolver {
    private DestinationResolver() { }

    private static final Pattern DIRECTIONS = Pattern.compile("\\b(where|how (do|can|to|would|should)|get(ting)? to|"
            + "go(ing)? to|way to|directions?|route|reach|take me|navigate)\\b|የት|እንዴት እሄዳለሁ", Pattern.CASE_INSENSITIVE);

    /**
     * Tells whether a sentence asks for a way somewhere.
     * @param text the text
     * @return true if it does
     */
    public static boolean asksForDirections(String text) { return DIRECTIONS.matcher(text).find(); }

    /**
     * Finds the places a sentence names; several results mean it is ambiguous.
     * @param text the text
     * @param all all campus locations
     * @return the best matching places
     */
    public static List<CampusLocation> find(String text, List<CampusLocation> all) {
        List<String> words = QuestionMatcher.words(text);
        List<CampusLocation> best = new ArrayList<>();
        int top = 0;
        for (CampusLocation location : all) {
            int score = 0;
            for (String term : location.searchTerms()) {
                List<String> t = QuestionMatcher.words(term);
                for (int i = 0; i + t.size() <= words.size() && !t.isEmpty(); i++) {
                    boolean same = true;
                    for (int j = 0; j < t.size(); j++) same &= QuestionMatcher.similar(words.get(i + j), t.get(j));
                    if (same) score = Math.max(score, t.size());
                }
            }
            if (score > top) {
                top = score;
                best.clear();
            }
            if (score == top && score > 0) best.add(location);
        }
        return best;
    }
}
