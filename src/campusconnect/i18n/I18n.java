package campusconnect.i18n;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Interface text in English or Amharic, loaded from resources/i18n.
 *
 * @author CampusConnect, Group 4
 */
public final class I18n {
    private static final Map<String, Properties> BUNDLES = Map.of("en", load("en"), "am", load("am"));
    private static volatile String language = "en";

    private I18n() { }

    private static Properties load(String code) {
        try (InputStream in = I18n.class.getResourceAsStream("/i18n/messages_" + code + ".properties")) {
            Properties p = new Properties();
            p.load(new InputStreamReader(Objects.requireNonNull(in), StandardCharsets.UTF_8));
            return p;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Creates this object from "en" or "am"; anything else selects English..
     *
     * @param code "en" or "am"; anything else selects English.
     */
    public static void setLanguage(String code) { language = "am".equals(code) ? "am" : "en"; }

    /**
     * Returns the current language code.
     *
     * @return the current language code
     */
    public static String language() { return language; }

    /**
     * Returns true when Amharic is selected.
     *
     * @return true when Amharic is selected
     */
    public static boolean amharic() { return language.equals("am"); }

    /**
     * Looks up interface text.
     *
     * @param key translation key
     * @param args values for {0}, {1} and so on
     * @return the text in the current language, English if missing, or the key itself
     */
    public static String t(String key, Object... args) {
        String s = BUNDLES.get(language).getProperty(key, BUNDLES.get("en").getProperty(key, key));
        if (args.length == 0) return s;
        String[] text = Arrays.stream(args).map(String::valueOf).toArray(String[]::new);
        return new MessageFormat(s.replace("'", "''")).format(text);
    }

    /**
     * Translates a database value when a translation exists for it.
     *
     * @param key translation key
     * @param stored the value held in the database
     * @return the Amharic translation in Amharic mode if present, otherwise the stored value
     */
    public static String data(String key, String stored) {
        String am = BUNDLES.get("am").getProperty(key);
        return amharic() && am != null ? am : stored;
    }

    /**
     * Translates a campus place name.
     * @param name display name
     * @return the display name
     */
    public static String place(String name) {
        return data("place." + name.toLowerCase(Locale.ROOT).replace(' ', '_'), name);
    }

    /**
     * Formats a date with its weekday.
     * @param d the date
     * @return the text
     */
    public static String date(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern(amharic() ? "EEEE፣ MMMM d, yyyy" : "EEEE, MMMM d, yyyy",
                Locale.forLanguageTag(amharic() ? "am" : "en")));
    }
}
