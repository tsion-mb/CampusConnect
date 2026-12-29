package campusconnect.service;

import campusconnect.data.ContentRepository;
import campusconnect.data.ContentRepository.Row;
import campusconnect.i18n.I18n;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

/** Answers date questions from the calendar table. No date is written in code here. */
public class CalendarService {
    private static final Map<String, String> HOLIDAYS = Map.of("genna", "genna|christmas", "timkat", "timkat|epiphany",
            "adwa", "adwa", "fitr", "fitr|\\beid\\b(?!.*adha)", "siklet", "siklet|good friday", "fasika", "fasika|easter",
            "patriots", "patriot", "adha", "adha|\\beid\\b(?!.*fitr)");
    private final ContentRepository content;

    /**
     * Creates this object from source of calendar rows.
     *
     * @param content source of calendar rows
     */
    public CalendarService(ContentRepository content) { this.content = content; }

    private static boolean has(String q, String regex) { return Pattern.compile(regex).matcher(q).find(); }

    /**
     * Returns all calendar rows in date order.
     *
     * @return all calendar rows in date order
     */
    public List<Row> events() { return content.all(ContentRepository.Table.CALENDAR); }

    /**
     * Returns the quarter whose dates include the day, if any.
     *
     * @return the quarter whose dates include the day, if any
     */
    public Optional<String> currentQuarter(LocalDate day) {
        List<Row> all = events();
        return all.stream().filter(r -> r.get("code").equals("quarter_begins") && !day.isBefore(start(r)))
                .map(r -> r.get("quarter"))
                .filter(q -> all.stream().anyMatch(e -> e.get("quarter").equals(q) && e.get("code").equals("quarter_ends")
                        && !day.isAfter(start(e))))
                .findFirst();
    }

    private Optional<String> nextQuarter(LocalDate day) {
        return events().stream().filter(r -> r.get("code").equals("quarter_begins") && start(r).isAfter(day))
                .map(r -> r.get("quarter")).findFirst();
    }

    private static LocalDate start(Row r) { return LocalDate.parse(r.get("start_date")); }

    /**
     * Returns one readable line such as "Final examinations: Monday, ... to Friday, ...".
     *
     * @return one readable line such as "Final examinations: Monday, ... to Friday, ..."
     */
    public static String line(Row r) {
        String key = (r.get("quarter").equals("holiday") ? "holiday." : "event.") + r.get("code");
        String when = I18n.date(start(r));
        if (!r.get("end_date").equals(r.get("start_date"))) when += " – " + I18n.date(LocalDate.parse(r.get("end_date")));
        return I18n.data(key, r.get("title")) + ": " + when
                + (r.get("tentative").equals("yes") ? " (" + I18n.t("cal.tentative") + ")" : "");
    }

    /**
     * Handles a student's question.
     *
     * @param question the student's words in English
     * @param today current date in Addis Ababa
     * @return the dated answer, or empty when the question is not about the calendar
     */
    public Optional<String> answer(String question, LocalDate today) {
        String q = question.toLowerCase(Locale.ROOT);
        if (has(q, "grade|grading|gpa|where ")) return Optional.empty();
        List<String> named = HOLIDAYS.entrySet().stream().filter(e -> has(q, e.getValue())).map(Map.Entry::getKey).toList();
        if (!named.isEmpty() || has(q, "holiday")) {
            List<Row> rows = events().stream().filter(r -> r.get("quarter").equals("holiday")
                    && (named.isEmpty() || named.contains(r.get("code")))).toList();
            return reply(I18n.t("q.holiday"), rows);
        }
        if (!has(q, "when|date|deadline|calendar|which day|schedule of")) return Optional.empty();
        if (has(q, "admission|appl")) {
            return reply(I18n.t("q.admission"), events().stream().filter(r -> r.get("quarter").equals("admission")
                    && (!has(q, "open") || r.get("code").endsWith("opening"))
                    && (!has(q, "clos|deadline") || r.get("code").endsWith("closing"))).toList());
        }
        String code = null;
        if (has(q, "paper|submi")) code = "paper";
        else if (has(q, "exam|finals")) code = "exams";
        else if (has(q, "class|instruction|lesson")) code = has(q, "end|finish|last|over") ? "instruction_ends" : "instruction_begins";
        else if (has(q, "quarter|semester") && has(q, "end|finish|over")) code = "quarter_ends";
        else if (has(q, "quarter|semester") && has(q, "begin|start|open")) code = "quarter_begins";
        boolean general = has(q, "calendar|quarter|semester");
        if (code == null && !general) return Optional.empty();

        String quarter = has(q, "fall|autumn") ? "fall2026" : has(q, "winter") ? "winter2027"
                : has(q, "spring") ? "spring2027" : null;
        if (quarter == null && has(q, "next|upcoming")) quarter = nextQuarter(today).orElse(null);
        if (quarter == null && (code != null || has(q, "current|this")))
            quarter = currentQuarter(today).or(() -> nextQuarter(today)).orElse(null);
        String wanted = quarter, event = code;
        List<Row> rows = events().stream().filter(r -> !r.get("quarter").equals("holiday") && !r.get("quarter").equals("admission")
                && (wanted == null || r.get("quarter").equals(wanted)) && (event == null || r.get("code").equals(event))).toList();
        return reply(wanted == null ? I18n.t("cal.title") : I18n.t("q." + wanted), rows);
    }

    private static Optional<String> reply(String title, List<Row> rows) {
        if (rows.isEmpty()) return Optional.empty();
        StringBuilder out = new StringBuilder("**" + title + "**\n");
        String quarter = "";
        for (Row r : rows) {
            if (rows.size() > 8 && !quarter.equals(r.get("quarter"))) {
                quarter = r.get("quarter");
                out.append('\n').append(I18n.t("q." + quarter)).append('\n');
            }
            out.append(line(r)).append('\n');
        }
        return Optional.of(out.toString().strip());
    }
}
