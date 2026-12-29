package campusconnect.service;

import campusconnect.model.Matchable;
import java.util.*;

/**
 * Rule-based text matcher.
 */
public class QuestionMatcher {
    /**
     * Lowest score accepted as an answer.
     */
    public static final double THRESHOLD = 2.0;

    private static final Set<String> STOP = Set.of(("a an the is are am was be do does can could i we you me my our "
            + "to of on in at for from with and or it its there here this that what where when who how which "
            + "please want need some any get find tell about show go way sit campus university institute "
            + "shaggar many much have has will would should").split(" "));

    private static final Map<String, String> SYNONYMS = Map.ofEntries(
            Map.entry("reading", "read"), Map.entry("borrowing", "borrow"), Map.entry("studying", "study"),
            Map.entry("eating", "eat"), Map.entry("cafe", "cafeteria"), Map.entry("hostel", "dorm"),
            Map.entry("telephone", "phone"), Map.entry("mail", "email"), Map.entry("finals", "exam"),
            Map.entry("test", "exam"), Map.entry("faculty", "department"), Map.entry("holidays", "holiday"),
            Map.entry("fitness", "gym"), Map.entry("labs", "lab"));

    /**
     * A candidate record with its confidence score.
     * @param item item
     * @param score score
     */
    public record Match<T>(T item, double score) { }

    /** Lower-case words with punctuation removed, plurals and synonyms folded, "05" read as "5". */
    static List<String> words(String text) {
        List<String> out = new ArrayList<>();
        for (String w : text.toLowerCase(Locale.ROOT).replace("'", "").split("[^\\p{L}\\p{N}]+")) {
            if (w.isEmpty()) continue;
            w = w.replaceFirst("^0+(?=\\d)", "");
            w = SYNONYMS.getOrDefault(w, w);
            if (w.length() > 3 && w.endsWith("ies")) w = w.substring(0, w.length() - 3) + "y";
            else if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us")) w = w.substring(0, w.length() - 1);
            out.add(SYNONYMS.getOrDefault(w, w));
        }
        return out;
    }

    /** True if equal, or within one edit (including a swap) for words of five letters or more. */
    static boolean similar(String a, String b) {
        if (a.equals(b)) return true;
        if (Math.min(a.length(), b.length()) < 4 || Math.max(a.length(), b.length()) < 5) return false;
        if (a.length() > b.length()) { String t = a; a = b; b = t; }
        if (b.length() - a.length() > 1 || a.charAt(0) != b.charAt(0)) return false;
        int i = 0;
        while (i < a.length() && a.charAt(i) == b.charAt(i)) i++;
        if (a.length() != b.length()) return a.substring(i).equals(b.substring(i + 1));
        if (i + 1 < a.length() && a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i))
            return a.substring(i + 2).equals(b.substring(i + 2));
        return a.substring(i + 1).equals(b.substring(i + 1));
    }

    double score(String question, Matchable item) {
        List<String> asked = words(question);
        String joined = " " + String.join(" ", asked) + " ";
        List<String> meaningful = asked.stream().filter(w -> !STOP.contains(w)).toList();
        double total = 0;
        Set<String> used = new HashSet<>();
        for (String term : item.searchTerms()) {
            List<String> t = words(term);
            if (t.size() > 1 && joined.contains(" " + String.join(" ", t) + " ")) total += 2.0 * t.size();
            else if (t.size() == 1 && !STOP.contains(t.get(0))) {
                for (String w : meaningful) {
                    if (similar(w, t.get(0)) && used.add(w)) {
                        total += w.equals(t.get(0)) ? 2.5 : 2.0;
                        break;
                    }
                }
            }
        }
        for (String w : words(item.getTitle()))
            if (!STOP.contains(w) && meaningful.contains(w)) total += 1.0;
        return total;
    }

    /**
     * Scores records against a question.
     * @param question the words asked
     * @param items records to score
     * @param <T> the item type
     * @return matches, best first
     */
    public <T extends Matchable> List<Match<T>> rank(String question, List<T> items) {
        List<Match<T>> out = new ArrayList<>();
        for (T item : items) {
            double s = score(question, item);
            if (s >= THRESHOLD) out.add(new Match<>(item, s));
        }
        out.sort((a, b) -> Double.compare(b.score(), a.score()));
        return out;
    }

    /**
     * Picks the best record.
     * @param question the words asked
     * @param items records to score
     * @param <T> the item type
     * @return the best match, if any
     */
    public <T extends Matchable> Optional<T> findMatch(String question, List<T> items) {
        return rank(question, items).stream().findFirst().map(Match::item);
    }
}
