package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.data.ContentRepository.Row;
import campusconnect.i18n.I18n;
import campusconnect.service.EthiopiaTime;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** The academic calendar, one card per quarter, read from the database. */
class CalendarPanel extends Page {
    private final AppContext app;
    private final JPanel body;

    CalendarPanel(AppContext app) {
        this.app = app;
        body = scrollingBody();
    }

    @Override void open(String view) {
        body.removeAll();
        LocalDate today = EthiopiaTime.now().toLocalDate();
        String current = app.calendar.currentQuarter(today).orElse(null);
        body.add(heading(I18n.t("cal.title"), I18n.t("cal.sub")));
        if (current == null) body.add(Theme.text(I18n.t("cal.nocurrent"), 13, false, Theme.MUTED));
        Map<String, List<Row>> groups = new LinkedHashMap<>();
        for (String q : new String[]{"admission", "fall2026", "winter2027", "spring2027", "holiday"}) groups.put(q, new ArrayList<>());
        app.calendar.events().forEach(r -> groups.computeIfAbsent(r.get("quarter"), k -> new ArrayList<>()).add(r));
        groups.forEach((quarter, rows) -> {
            if (rows.isEmpty()) return;
            boolean now = quarter.equals(current);
            JPanel card = Flex.card(Theme.text(I18n.data("q." + quarter, I18n.t("q." + quarter))
                    + (now ? "  •  " + I18n.t("cal.now") : ""), 16, true, now ? Theme.ACCENT : Theme.TEXT));
            for (Row r : rows) card.add(row(r));
            body.add(card);
        });
        body.revalidate();
        body.repaint();
    }

    private static JPanel row(Row r) {
        String key = (r.get("quarter").equals("holiday") ? "holiday." : "event.") + r.get("code");
        String when = I18n.date(LocalDate.parse(r.get("start_date")));
        if (!r.get("end_date").equals(r.get("start_date"))) when += "\n– " + I18n.date(LocalDate.parse(r.get("end_date")));
        boolean tentative = r.get("tentative").equals("yes");
        JPanel p = Flex.grid(Theme.px(250), 6,
                Theme.text(I18n.data(key, r.get("title")) + (tentative ? "  [" + I18n.t("cal.tentative") + "]" : ""),
                        13, true, tentative ? Theme.DANGER : Theme.TEXT),
                Theme.text(when, 13, false, Theme.TEXT));
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                new EmptyBorder(6, 0, 2, 0)));
        return p;
    }
}
