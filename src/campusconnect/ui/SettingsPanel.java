package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import javax.swing.*;

/** Appearance, colour theme, font size and language; saved in the database. */
class SettingsPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel body;

    SettingsPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        body = scrollingBody();
    }

    /** One group of choices; options are {value, label}. */
    private JPanel group(String title, String key, String fallback, String[][] options) {
        String chosen = app.settings.get(key, fallback);
        JPanel grid = Flex.grid(Theme.px(190), 8);
        for (String[] o : options) {
            Runnable pick = () -> {
                app.settings.put(key, o[0]);
                // Rebuild after this click has finished being processed.
                SwingUtilities.invokeLater(() -> {
                    try {
                        frame.rebuild();
                    } catch (Exception e) {
                        Theme.error(frame, e.getMessage());
                    }
                });
            };
            JButton b = o[0].equals(chosen) ? Theme.primary("•  " + o[1], pick) : Theme.quiet(o[1], pick);
            b.setName(key + "=" + o[0]);
            grid.add(b);
        }
        return Flex.card(Theme.text(title, 15, true, Theme.TEXT), grid);
    }

    @Override void open(String view) {
        body.removeAll();
        body.add(heading(I18n.t("set.title"), I18n.t("set.sub")));
        body.add(group(I18n.t("set.appearance"), "ui.dark", "false",
                new String[][]{{"false", I18n.t("set.light")}, {"true", I18n.t("set.dark")}}));
        body.add(group(I18n.t("set.colors"), "ui.theme", "graphite",
                Theme.PALETTES.entrySet().stream().map(e -> new String[]{e.getKey(), e.getValue()[0]}).toArray(String[][]::new)));
        body.add(group(I18n.t("set.font"), "ui.font", "medium",
                new String[][]{{"small", I18n.t("set.small")}, {"medium", I18n.t("set.medium")}, {"large", I18n.t("set.large")}}));
        body.add(group(I18n.t("set.language"), "ui.lang", "en", new String[][]{{"en", "English"}, {"am", "አማርኛ"}}));
        body.add(Flex.card(Theme.text(I18n.t("set.staff"), 15, true, Theme.TEXT),
                Theme.link(I18n.t("admin.signin"), frame::signIn)));
        body.revalidate();
        body.repaint();
    }
}
