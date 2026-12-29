package campusconnect.service;

import campusconnect.model.CampusLocation;
import java.util.*;
import java.util.regex.*;

/** Separates "where I am" from the rest of a sentence, without guessing. */
final class StartParser {
    private StartParser() { }

    /**
     * The result.
     *
     * @param stated true if the sentence says where the student is
     * @param places places matching that statement; exactly one is a clear answer
     * @param rest the sentence without the statement
     */
    record Parsed(boolean stated, List<CampusLocation> places, String rest) { }

    private static final String END = "(?=\\s*(?:[,.;!?]|->|\\b(?:to|and|but|how|where|what|when|can|could|take|give|show|i|please)\\b|$))";
    private static final Pattern AT = Pattern.compile("\\b(?:i am|i'm|i’m|im|we are|we're|my (?:current )?location is|"
            + "currently|starting)\\s+(?:(?:now|currently|right now|still|standing)\\s+)*"
            + "(?:(?:at|in|near|inside|outside|by|from)\\s+|(?<=is ))(.+?)" + END);
    private static final Pattern FROM = Pattern.compile("\\bfrom\\s+(.+?)" + END);
    private static final Pattern PAIR = Pattern.compile("^(.+?)\\s*(?:\\bto\\b|->|→)\\s*(.+)$");

    static Parsed parse(String question, List<CampusLocation> all, boolean expecting) {
        String q = question.toLowerCase(Locale.ROOT).trim();
        Matcher at = AT.matcher(q);
        if (at.find()) return cut(q, at, all);
        // "from" only names a starting place in a journey, not in "what can I borrow from the library".
        if (expecting || q.startsWith("from ") || DestinationResolver.asksForDirections(q)) {
            Matcher from = FROM.matcher(q);
            if (from.find()) return cut(q, from, all);
        }
        // "dining hall to clinic"
        Matcher pair = PAIR.matcher(q);
        if (pair.find() && !DestinationResolver.asksForDirections(pair.group(1))) {
            var left = DestinationResolver.find(pair.group(1), all);
            if (!left.isEmpty() && !DestinationResolver.find(pair.group(2), all).isEmpty())
                return new Parsed(true, left, "how do i get to " + pair.group(2));
        }
        return new Parsed(false, List.of(), question);
    }

    private static Parsed cut(String q, Matcher m, List<CampusLocation> all) {
        String rest = (q.substring(0, m.start()) + " " + q.substring(m.end())).trim();
        return new Parsed(true, DestinationResolver.find(m.group(1), all), rest);
    }

    /** True if nothing but filler is left, so the message only told us where the student is. */
    static boolean onlyFiller(String rest) {
        return rest.replaceAll("\\b(now|actually|and|so|ok|okay|hi|hello|hey|currently|right|please|am|i|the|but|sorry|no)\\b", "")
                .replaceAll("[^\\p{L}\\p{N}]", "").isEmpty();
    }

    /** A bare place name such as "the library", as typed in reply to "where are you?". */
    static Optional<CampusLocation> bareName(String text, List<CampusLocation> all) {
        var found = DestinationResolver.find(text, all);
        if (found.size() != 1 || DestinationResolver.asksForDirections(text)) return Optional.empty();
        List<String> words = new ArrayList<>(QuestionMatcher.words(text));
        words.removeAll(List.of("at", "in", "near", "inside", "the", "a", "i", "am", "im", "from", "by", "now"));
        int longest = found.get(0).searchTerms().stream().mapToInt(t -> QuestionMatcher.words(t).size()).max().orElse(0);
        return words.size() <= longest ? Optional.of(found.get(0)) : Optional.empty();
    }
}
