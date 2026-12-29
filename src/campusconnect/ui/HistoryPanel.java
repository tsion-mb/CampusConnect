package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import java.awt.BorderLayout;
import javax.swing.*;

/** Saved conversations on this computer. */
class HistoryPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel rows = Flex.stack(10);

    HistoryPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        add(heading(I18n.t("hist.title"), I18n.t("hist.sub")), BorderLayout.NORTH);
        add(Flex.scroll(rows));
    }

    @Override void open(String view) {
        rows.removeAll();
        for (var c : app.conversations.recent(100)) {
            rows.add(Flex.card(Theme.text(c.title(), 15, true, Theme.TEXT),
                    Theme.text(c.startedAt(), 12, false, Theme.MUTED),
                    Flex.grid(120, 8,
                            Theme.primary(I18n.t("hist.open"), () -> frame.show("ask", "c:" + c.id())),
                            Theme.quiet(I18n.t("hist.delete"), () -> {
                                if (!Theme.confirm(this, I18n.t("hist.confirm"))) return;
                                app.conversations.delete(c.id());
                                open(null);
                            }))));
        }
        if (rows.getComponentCount() == 0)
            rows.add(Theme.text(I18n.t("hist.none"), 14, false, Theme.MUTED));
        rows.revalidate();
        rows.repaint();
    }
}
