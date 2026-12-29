package campusconnect.service;

import java.util.*;

/** Finds saved questions containing every typed word, anywhere in the question, partial words included. */
public final class QuestionSearch {
    private QuestionSearch() { }

    /**
     * Tests a question against the search box.
     *
     * @param typed the search box contents
     * @param question a question in any language
     * @return true if each typed word occurs somewhere in the question, ignoring case
     */
    public static boolean matches(String typed, String question) {
        String text = question.toLowerCase(Locale.ROOT);
        String[] words = typed.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\p{N}]+");
        boolean any = false;
        for (String w : words) {
            if (w.isEmpty()) continue;
            any = true;
            // "exams" should still find "examinations".
            String stem = w.length() > 4 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w;
            if (!text.contains(stem)) return false;
        }
        return any;
    }
}
