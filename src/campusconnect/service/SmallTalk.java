package campusconnect.service;

import java.util.*;
import java.util.regex.Pattern;

/** Predictable questions about the assistant itself, checked before any database search. */
public final class SmallTalk {
    private static final Map<String, Pattern> RULES = new LinkedHashMap<>();

    static {
        rule("chat.name", "(what is|whats) your name|who are you|ስምህ ማን ነው|ስምሽ ማን ነው|ማን ነህ");
        rule("chat.created", "who (created|made|built|developed) (you|this( app)?|campusconnect)|ማን ሠራህ|ማን ሰራህ");
        rule("chat.whatis", "what is campus ?connect|campusconnect ምንድን ነው");
        rule("chat.do", "(what can you do|what do you do|how can you help( me)?|help)|ምን ማድረግ ትችላለህ|እርዳኝ");
        rule("chat.based", "where are you (based|located|from)|የት ነው የምትገኘው");
        rule("chat.find", "what (information |info )?can i (find|get|ask)( here)?|ምን መረጃ አገኛለሁ");
        rule("chat.hello", "(hi|hello|hey|selam|good (morning|afternoon|evening))( there| campusconnect)?|ሰላም|እንደምን አደርክ");
        rule("chat.thanks", "(thanks|thank you)( so much| very much| a lot)?|አመሰግናለሁ|እናመሰግናለን");
    }

    private SmallTalk() { }

    private static void rule(String key, String regex) { RULES.put(key, Pattern.compile(regex)); }

    /**
     * Handles a student's question.
     *
     * @param question the student's words
     * @return the translation key of the matching reply, if the whole sentence is small talk
     */
    public static Optional<String> match(String question) {
        String q = question.toLowerCase(Locale.ROOT).replace("what's", "what is").replaceAll("[?!.,'፣።፧]", "")
                .replaceAll("\\s+", " ").trim();
        return RULES.entrySet().stream().filter(e -> e.getValue().matcher(q).matches()).map(Map.Entry::getKey).findFirst();
    }
}
