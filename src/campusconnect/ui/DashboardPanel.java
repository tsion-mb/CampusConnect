package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.data.ContentRepository;
import campusconnect.data.ContentRepository.Row;
import campusconnect.i18n.I18n;
import campusconnect.model.CampusLocation;
import campusconnect.service.EthiopiaTime;
import campusconnect.service.QuestionSearch;
import java.awt.*;
import java.time.Clock;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;

/** Home: greeting, question search, categories, destinations and recent chats. */
class DashboardPanel extends Page {
    static final List<String> CATEGORIES = List.of("calendar", "registration", "programs", "navigation",
            "services", "facilities", "exams");
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel body;

    DashboardPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        body = scrollingBody();
    }

    private static JTextArea section(String title) { return Theme.text(title, 17, true, Theme.TEXT); }

    private List<Row> questions() { return app.content.all(ContentRepository.Table.QUESTIONS); }

    private static String shown(Row q) {
        return I18n.amharic() && !q.get("text_am").isEmpty() ? q.get("text_am") : q.get("text");
    }

    private JButton question(Row q) {
        JButton b = Theme.button(shown(q), Theme.CARD, Theme.TEXT, () -> frame.ask(shown(q), q.get("text")));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setName("question");
        return b;
    }

    /** Search box with a live list of saved questions underneath. */
    private JPanel search(boolean withAsk) {
        JTextField field = Theme.field(I18n.t("home.search"));
        field.setName("search");
        JPanel results = Flex.stack(5);
        Runnable ask = () -> {
            if (!field.getText().isBlank()) frame.ask(field.getText(), field.getText());
        };
        field.addActionListener(e -> ask.run());
        List<Row> all = questions();
        Runnable filter = () -> {
            results.removeAll();
            String typed = field.getText();
            if (!typed.isBlank()) {
                List<Row> hits = all.stream().filter(q -> QuestionSearch.matches(typed, q.get("text"))
                        || QuestionSearch.matches(typed, q.get("text_am"))).limit(8).toList();
                results.add(Theme.text(I18n.t(hits.isEmpty() ? "home.nomatch" : "home.matches"), 12, true, Theme.MUTED));
                hits.forEach(q -> results.add(question(q)));
            }
            results.revalidate();
            body.revalidate();
            body.repaint();
        };
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter.run(); }
            public void removeUpdate(DocumentEvent e) { filter.run(); }
            public void changedUpdate(DocumentEvent e) { filter.run(); }
        });
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(field);
        if (withAsk) row.add(Theme.primary(I18n.t("home.ask"), ask), BorderLayout.EAST);
        return Flex.stack(8, row, results);
    }

    private JPanel hero() {
        JPanel hero = Flex.card(
                Theme.text(EthiopiaTime.greeting(Clock.systemUTC()) + " · " + I18n.t("home.question"), 26, true, Theme.TEXT),
                Theme.text(I18n.t("home.sub"), 13, false, Theme.MUTED), search(true));
        hero.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 6, 0, 0, Theme.ACCENT),
                new EmptyBorder(18, 18, 18, 18)));
        return hero;
    }

    @Override void open(String view) {
        body.removeAll();
        if (view != null && view.startsWith("cat:")) category(view.substring(4));
        else home();
        body.revalidate();
        body.repaint();
    }

    private void category(String key) {
        body.add(heading(I18n.t("cat." + key), I18n.t("cat." + key + ".d")));
        body.add(search(false));
        List<Row> mine = questions().stream().filter(q -> q.get("category").equals(key)).toList();
        if (mine.isEmpty()) body.add(Theme.text(I18n.t("cat.empty"), 14, false, Theme.MUTED));
        mine.forEach(q -> body.add(question(q)));
    }

    private void home() {
        body.add(hero());
        body.add(section(I18n.t("home.explore")));
        JPanel grid = Flex.grid(Theme.px(205), 12);
        for (String key : CATEGORIES) {
            JButton open = Theme.link(I18n.t("cat." + key), () -> frame.show("home", "cat:" + key));
            open.setName("cat:" + key);
            JPanel card = Flex.card(new Glyph(key), open, Theme.text(I18n.t("cat." + key + ".d"), 12, false, Theme.MUTED));
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            card.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) { open.doClick(); }
            });
            grid.add(card);
        }
        body.add(grid);
        List<String> popular = app.conversations.popularQuestions(3);
        if (!popular.isEmpty()) {
            body.add(section(I18n.t("home.popular")));
            popular.forEach(q -> body.add(Theme.button(q, Theme.CARD, Theme.TEXT, () -> frame.ask(q, q))));
        }
        body.add(section(I18n.t("home.destinations")));
        JPanel places = Flex.grid(Theme.px(230), 12);
        for (CampusLocation l : app.locations.findAll().stream().limit(6).toList())
            places.add(Flex.card(Theme.text(I18n.place(l.getName()), 15, true, Theme.TEXT),
                    Theme.text(l.status(), 12, false, Theme.MUTED),
                    Theme.quiet(I18n.t("show.map"), () -> frame.showRoute(0, l.getId()))));
        body.add(places);
        body.add(section(I18n.t("home.recent")));
        var recent = app.conversations.recent(3);
        if (recent.isEmpty()) body.add(Theme.text(I18n.t("home.norecent"), 13, false, Theme.MUTED));
        for (var c : recent) body.add(Theme.quiet(c.title(), () -> frame.show("ask", "c:" + c.id())));
    }
}
