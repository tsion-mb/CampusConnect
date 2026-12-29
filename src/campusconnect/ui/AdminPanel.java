package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.data.ContentRepository.Table;
import campusconnect.i18n.I18n;
import campusconnect.model.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.*;

/** Password-protected administration: statistics, records, locations and unanswered questions. */
class AdminPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel stats = Flex.grid(150, 10);
    private final JTextArea status = Theme.text("", 12, true, Theme.ROUTE);
    private final Map<Table, DefaultTableModel> contentModels = new LinkedHashMap<>();
    private final Map<Table, JTextArea> contentEmpty = new HashMap<>();
    private final DefaultTableModel info = model("ID", "Category", "Title", "Keywords");
    private final DefaultTableModel places = model("ID", "Name", "Category", "Position");
    private final DefaultTableModel missed = model("ID", "Question", "Times asked", "Last asked");

    AdminPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        if (app.admin.role() == Role.ADMIN) showConsole();
        else add(Theme.text(I18n.t("admin.denied"), 16, true, Theme.DANGER));
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private void showConsole() {
        removeAll();
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(heading(I18n.t("admin.title"), "CampusConnect"));
        JPanel account = new JPanel();
        account.setOpaque(false);
        account.add(Theme.quiet(I18n.t("admin.speed"), () -> {
            JTextField speed = new JTextField(String.valueOf(app.navigation.walkingSpeed()));
            form("Walking speed", new Object[]{"Metres per second", speed},
                    () -> app.admin.setWalkingSpeed(number(speed.getText())));
        }));
        account.add(Theme.quiet(I18n.t("admin.password"), this::changePassword));
        account.add(Theme.quiet(I18n.t("admin.signout"), () -> {
            frame.signOut();
        }));
        top.add(account, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.font(13, true));
        JComboBox<String> category = new JComboBox<>(new String[]{"All categories", "Academic", "Facility", "Student Service"});
        tabs.addTab(I18n.t("admin.info"), tab(info, category,
                Theme.primary(I18n.t("admin.add"), () -> editInfo(null, "")),
                t -> withRow(t, id -> app.information.findById(id).ifPresent(i -> editInfo(i, ""))),
                t -> withRow(t, id -> delete(() -> app.admin.deleteInformation(id)))));
        tabs.addTab(I18n.t("admin.locations"), tab(places, null,
                Theme.primary(I18n.t("admin.add"), () -> editPlace(null)),
                t -> withRow(t, id -> app.locations.findById(id).ifPresent(this::editPlace)),
                t -> withRow(t, id -> delete(() -> app.admin.deleteLocation(id)))));
        JTable questions = table(missed);
        JPanel unanswered = new JPanel(new BorderLayout(0, 8));
        unanswered.add(new JScrollPane(questions));
        unanswered.add(Flex.grid(160, 8,
                Theme.primary(I18n.t("admin.answer"), () -> withRow(questions, id -> {
                    String q = (String) questions.getValueAt(questions.getSelectedRow(), 1);
                    if (editInfo(null, q)) {
                        app.admin.dismissQuestion(id);
                        refresh();
                    }
                })),
                Theme.quiet(I18n.t("admin.dismiss"), () -> withRow(questions, id -> {
                    app.admin.dismissQuestion(id);
                    refresh();
                }))), BorderLayout.SOUTH);
        tabs.addTab(I18n.t("admin.unanswered"), unanswered);
        String[] titles = {"admin.calendar", "admin.meals", "admin.questions", "admin.departments", "admin.contacts",
                "admin.paths", "admin.nodes"};
        for (Table t : Table.values()) tabs.addTab(I18n.t(titles[t.ordinal()]), contentTab(t));
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        add(Flex.stack(8, top, stats, status), BorderLayout.NORTH);
        add(tabs);
        refresh();
        Theme.clear(this);
        revalidate();
        repaint();
    }

    private static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(Theme.px(30));
        t.setShowVerticalLines(false);
        t.setFillsViewportHeight(true);
        t.setFont(Theme.font(13, false));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(Theme.TINT);
        t.setSelectionForeground(Theme.TEXT);
        t.setAutoCreateRowSorter(true);
        t.getColumnModel().getColumn(0).setMaxWidth(60);
        return t;
    }

    /** A searchable table with Add, Edit and Delete. */
    private JPanel tab(DefaultTableModel m, JComboBox<String> category, JButton add,
                       java.util.function.Consumer<JTable> edit, java.util.function.Consumer<JTable> remove) {
        JTable t = table(m);
        JTextField search = Theme.field(I18n.t("admin.search"));
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(m);
        t.setRowSorter(sorter);
        Runnable filter = () -> {
            List<RowFilter<Object, Object>> all = new ArrayList<>();
            all.add(RowFilter.regexFilter("(?i)" + Pattern.quote(search.getText())));
            if (category != null && category.getSelectedIndex() > 0)
                all.add(RowFilter.regexFilter("^" + category.getSelectedItem() + "$", 1));
            sorter.setRowFilter(RowFilter.andFilter(all));
        };
        search.addCaretListener(e -> filter.run());
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.add(search);
        if (category != null) {
            category.addActionListener(e -> filter.run());
            bar.add(category, BorderLayout.EAST);
        }
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(t));
        p.add(Flex.grid(140, 8, add, Theme.quiet(I18n.t("admin.edit"), () -> edit.accept(t)),
                Theme.button(I18n.t("admin.delete"), Theme.DANGER, Theme.ON_ACCENT, () -> remove.accept(t))), BorderLayout.SOUTH);
        return p;
    }

    private void withRow(JTable t, java.util.function.IntConsumer action) {
        if (t.getSelectedRow() < 0) Theme.error(this, I18n.t("admin.select"));
        else action.accept((Integer) t.getValueAt(t.getSelectedRow(), 0));
    }

    private void delete(Runnable work) {
        if (Theme.confirm(this, I18n.t("admin.confirm"))) {
            work.run();
            refresh();
            status.setText("• " + I18n.t("admin.deleted"));
        }
    }

    private static JTextArea area(String value) {
        JTextArea a = new JTextArea(value, 3, 30);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    /** Shows the form until the input is valid or the administrator cancels. */
    private boolean form(String title, Object[] fields, Runnable save) {
        while (JOptionPane.showConfirmDialog(this, fields, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                save.run();
                refresh();
                status.setText("• " + I18n.t("admin.saved"));
                return true;
            } catch (RuntimeException e) {
                Theme.error(this, e.getMessage());
            }
        }
        return false;
    }

    private boolean editInfo(InformationItem old, String question) {
        JComboBox<String> category = new JComboBox<>(new String[]{"Academic", "Facility", "Student Service"});
        JTextField title = new JTextField(old == null ? question : old.getTitle());
        JTextField keywords = new JTextField(old == null ? question : old.getKeywords());
        JTextArea answer = area(old == null ? "" : old.getAnswer());
        JTextField source = new JTextField(old == null ? "" : old.getSource());
        JTextArea amharic = area(old == null ? "" : app.information.amharicAnswer(old.getId()).orElse(""));
        JComboBox<String> place = new JComboBox<>();
        List<CampusLocation> all = app.locations.findAll();
        place.addItem("No linked location");
        for (CampusLocation l : all) {
            place.addItem(l.getName());
            if (old != null && Objects.equals(old.getLocationId(), l.getId())) place.setSelectedItem(l.getName());
        }
        if (old != null) category.setSelectedItem(old.getCategory());
        return form(old == null ? "Add information" : "Edit information", new Object[]{"Category", category, "Title", title,
                "Keywords and phrases, separated by commas", keywords, "Answer", new JScrollPane(answer),
                "Source", source, "Location", place, "Amharic answer (optional)", new JScrollPane(amharic)}, () -> {
            InformationItem item = InformationItem.of((String) category.getSelectedItem(), 0, title.getText(),
                    keywords.getText(), answer.getText(), source.getText());
            int i = place.getSelectedIndex();
            item.setLocationId(i <= 0 ? null : all.get(i - 1).getId());
            int id = old == null ? app.admin.addInformation(item) : old.getId();
            if (old != null) app.admin.updateInformation(id, item);
            app.admin.setAmharicAnswer(id, amharic.getText());
        });
    }

    private void editPlace(CampusLocation old) {
        JTextField name = new JTextField(old == null ? "" : old.getName());
        JTextField category = new JTextField(old == null ? "Building" : old.getCategory());
        JTextField department = new JTextField(old == null ? "" : old.getDepartment());
        JTextArea description = area(old == null ? "" : old.getDescription());
        JTextField landmarks = new JTextField(old == null ? "" : old.getLandmarks());
        JTextField lat = new JTextField(old == null || !old.hasCoordinates() ? "" : old.getLatitude().toString());
        JTextField lng = new JTextField(old == null || !old.hasCoordinates() ? "" : old.getLongitude().toString());
        JTextField aliases = new JTextField(old == null ? "" : String.join(", ", old.getAliases()));
        JComboBox<String> status = new JComboBox<>(new String[]{"active", "under construction", "unavailable"});
        if (old != null) status.setSelectedItem(old.getStatus());
        JCheckBox verified = new JCheckBox("I checked this position on site (verified)", old != null && old.isVerified());
        form(old == null ? "Add location" : "Edit location", new Object[]{"Name", name, "Category", category,
                "Department", department, "Description", new JScrollPane(description), "Nearby landmarks", landmarks,
                "Latitude", lat, "Longitude", lng, "Other names, separated by commas", aliases, "Status", status, verified}, () ->
                app.admin.saveLocation(new CampusLocation(old == null ? 0 : old.getId(), name.getText(),
                        category.getText(), department.getText(), description.getText(), landmarks.getText(),
                        number(lat.getText()), number(lng.getText()), verified.isSelected(),
                        Arrays.stream(aliases.getText().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList(), (String) status.getSelectedItem())));
    }

    private static Double number(String s) {
        if (s.isBlank()) return null;
        try {
            return Double.valueOf(s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Coordinates must be numbers, for example 8.8966");
        }
    }

    private void changePassword() {
        JPasswordField a = new JPasswordField(), b = new JPasswordField();
        form("Change password", new Object[]{"New password (8 or more characters)", a, "Repeat it", b}, () -> {
            if (!Arrays.equals(a.getPassword(), b.getPassword()))
                throw new IllegalArgumentException("The two passwords do not match.");
            app.admin.changePassword(a.getPassword());
        });
    }

    /** Table with add, edit and delete for one content table. */
    private JPanel contentTab(Table table) {
        DefaultTableModel m = model(java.util.stream.Stream.concat(java.util.stream.Stream.of("ID"),
                table.columns.stream()).toArray(String[]::new));
        contentModels.put(table, m);
        JTextArea empty = Theme.text(I18n.t("admin.nothing"), 13, false, Theme.MUTED);
        contentEmpty.put(table, empty);
        JPanel p = tab(m, null, Theme.primary(I18n.t("admin.add"), () -> editRow(table, 0)),
                t -> withRow(t, id -> editRow(table, id)),
                t -> withRow(t, id -> delete(() -> app.admin.deleteContent(table, id))));
        JPanel wrap = new JPanel(new BorderLayout(0, 4));
        wrap.add(p);
        wrap.add(empty, BorderLayout.NORTH);
        return wrap;
    }

    private void editRow(Table table, int id) {
        var row = app.content.all(table).stream().filter(r -> r.id() == id).findFirst();
        List<Object> fields = new ArrayList<>();
        Map<String, JTextField> inputs = new LinkedHashMap<>();
        for (String column : table.columns) {
            JTextField f = new JTextField(row.map(r -> r.get(column)).orElse(column.equals("tentative") ? "no" : ""), 34);
            inputs.put(column, f);
            fields.add(column.replace('_', ' ') + (column.endsWith("_date") ? " (2027-01-31)" : column.endsWith("_time") ? " (07:15)" : ""));
            fields.add(f);
        }
        form(I18n.t(id == 0 ? "admin.add" : "admin.edit"), fields.toArray(), () -> {
            Map<String, String> values = new HashMap<>();
            inputs.forEach((k, v) -> values.put(k, v.getText()));
            app.admin.saveContent(table, id, values);
        });
    }

    private static JPanel stat(long value, String label) {
        return Flex.card(Theme.text(String.valueOf(value), 24, true, Theme.ACCENT),
                Theme.text(I18n.t(label), 12, false, Theme.MUTED));
    }

    @Override void open(String view) {
        status.setText("");
        refresh();
    }

    private void refresh() {
        if (app.admin.role() != Role.ADMIN) return;
        info.setRowCount(0);
        places.setRowCount(0);
        missed.setRowCount(0);
        var items = app.information.getAllInformation();
        var all = app.locations.findAll();
        var questions = app.conversations.unanswered();
        items.forEach(i -> info.addRow(new Object[]{i.getId(), i.getCategory(), i.getTitle(), i.getKeywords()}));
        all.forEach(l -> places.addRow(new Object[]{l.getId(), l.getName(), l.getCategory(), l.status()}));
        questions.forEach(q -> missed.addRow(new Object[]{q.id(), q.question(), q.times(), q.lastAsked()}));
        contentModels.forEach((table, m) -> {
            m.setRowCount(0);
            for (var r : app.content.all(table)) {
                List<Object> cells = new ArrayList<>();
                cells.add(r.id());
                table.columns.forEach(c -> cells.add(r.get(c)));
                m.addRow(cells.toArray());
            }
            contentEmpty.get(table).setVisible(m.getRowCount() == 0);
        });
        stats.removeAll();
        stats.add(stat(items.size(), "admin.records"));
        stats.add(stat(all.size(), "admin.locations"));
        stats.add(stat(all.stream().filter(CampusLocation::isVerified).count(), "admin.verified"));
        stats.add(stat(questions.size(), "admin.unanswered"));
        stats.revalidate();
        stats.repaint();
    }
}
