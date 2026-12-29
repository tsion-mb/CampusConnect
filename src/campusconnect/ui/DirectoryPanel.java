package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import campusconnect.model.CampusLocation;
import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.event.*;

/** Searchable directory of campus locations. */
class DirectoryPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JTextField search = Theme.field(I18n.t("dirp.sub"));
    private final JPanel results = Flex.grid(Theme.px(280), 12);

    DirectoryPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { fill(); }
            public void removeUpdate(DocumentEvent e) { fill(); }
            public void changedUpdate(DocumentEvent e) { fill(); }
        });
        add(Flex.stack(12, heading(I18n.t("dirp.title"), I18n.t("dirp.sub")), search), BorderLayout.NORTH);
        add(Flex.scroll(results));
    }

    private void fill() {
        results.removeAll();
        for (CampusLocation l : app.chatbot.searchLocations(search.getText())) {
            String detail = l.getDescription()
                    + (l.getDepartment().isEmpty() ? "" : "\n" + l.getDepartment())
                    + (l.getLandmarks().isEmpty() ? "" : "\n" + l.getLandmarks())
                    + (l.getAliases().isEmpty() ? "" : "\n" + I18n.t("dirp.alias") + ": " + String.join(", ", l.getAliases()));
            results.add(Flex.card(Theme.text(I18n.place(l.getName()), 16, true, Theme.TEXT),
                    Theme.text(l.status(), 12, true, Theme.ACCENT),
                    Theme.text(detail, 13, false, Theme.MUTED),
                    Theme.quiet(I18n.t("show.map"), () -> frame.showRoute(0, l.getId()))));
        }
        if (results.getComponentCount() == 0) results.add(Theme.text(I18n.t("dirp.none"), 14, false, Theme.MUTED));
        results.revalidate();
        results.repaint();
    }

    @Override void open(String view) { fill(); }
}
