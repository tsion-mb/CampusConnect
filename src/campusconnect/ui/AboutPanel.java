package campusconnect.ui;

import campusconnect.i18n.I18n;
import javax.swing.*;

/** What CampusConnect is, why it exists and who works on it. */
class AboutPanel extends Page {
    private static final String[][] TEAM = {
            {"Tsion Mulat Beyene", "role.tsion"}, {"Hasset Gedion Ayalew", "role.hasset"},
            {"Muktar Mama Ibrahim", "role.muktar"}, {"Oliyad Shiferaw Zewdie", "role.oliyad"},
            {"Mustefa Nuguse Bone", "role.mustefa"}};
    private final JPanel body;

    AboutPanel() { body = scrollingBody(); }

    private static JPanel part(String title, String text) {
        return Flex.card(Theme.text(I18n.t(title), 15, true, Theme.ACCENT), Theme.text(I18n.t(text), 14, false, Theme.TEXT));
    }

    @Override void open(String view) {
        body.removeAll();
        body.add(heading(I18n.t("about.title"), I18n.t("institute")));
        body.add(Theme.text(I18n.t("about.intro"), 15, false, Theme.TEXT));
        body.add(Flex.grid(Theme.px(320), 14, part("about.purpose", "about.purpose.t"), part("about.mission", "about.mission.t")));
        body.add(part("about.goals", "about.goals.t"));
        body.add(part("about.demo", "about.demo.t"));
        body.add(Theme.text(I18n.t("about.team"), 17, true, Theme.TEXT));
        JPanel team = Flex.grid(Theme.px(240), 12);
        for (String[] m : TEAM)
            team.add(Flex.card(Theme.text(m[0], 14, true, Theme.TEXT), Theme.text(I18n.t(m[1]), 12, false, Theme.MUTED)));
        body.add(team);
        body.revalidate();
        body.repaint();
    }
}
