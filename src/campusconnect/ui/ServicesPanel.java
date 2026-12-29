package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.data.ContentRepository;
import campusconnect.data.ContentRepository.Row;
import campusconnect.i18n.I18n;
import campusconnect.model.InformationItem;
import java.awt.BorderLayout;
import javax.swing.*;

/** Contact cards with clickable email, phone, website and office location. */
class ServicesPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel body;

    ServicesPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        body = scrollingBody();
    }

    private void line(JPanel card, String label, String value, Runnable action, String name) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel l = new JLabel(I18n.t(label));
        l.setFont(Theme.font(12, true));
        l.setForeground(Theme.MUTED);
        l.setPreferredSize(new java.awt.Dimension(Theme.px(92), 22));
        row.add(l, BorderLayout.WEST);
        JButton b = Theme.link(value, action);
        b.setName(name);
        row.add(b);
        card.add(row);
    }

    @Override void open(String view) {
        body.removeAll();
        body.add(heading(I18n.t("svc.title"), I18n.t("svc.sub")));
        JPanel grid = Flex.grid(Theme.px(320), 14);
        for (Row c : app.content.all(ContentRepository.Table.CONTACTS)) {
            String key = "contact." + c.get("code");
            JPanel card = Flex.card(Theme.text(I18n.data(key, c.get("name")), 16, true, Theme.TEXT),
                    Theme.text(I18n.data(key + ".d", c.get("description")), 13, false, Theme.MUTED));
            String email = c.get("email"), phone = c.get("phone"), web = c.get("website"), place = c.get("location_id");
            if (!email.isEmpty()) line(card, "svc.email", email, () -> Theme.open(this, "mailto:" + email), "email");
            if (!phone.isEmpty()) line(card, "svc.phone", phone, () -> Theme.open(this, "tel:" + phone.replaceAll("[^+0-9]", "")), "phone");
            if (!web.isEmpty()) line(card, "svc.web", web.replaceFirst("https?://", ""), () -> Theme.open(this, web), "web");
            if (!place.isEmpty()) app.locations.findById(Integer.parseInt(place)).ifPresent(l ->
                    line(card, "svc.office", I18n.place(l.getName()), () -> frame.showRoute(0, l.getId()), "office"));
            grid.add(card);
        }
        body.add(grid);
        var more = app.information.getAllInformation().stream()
                .filter(i -> i.getCategory().equals("Student Service")).toList();
        if (!more.isEmpty()) body.add(Theme.text(I18n.t("svc.more"), 16, true, Theme.TEXT));
        for (InformationItem i : more)
            body.add(Flex.card(Theme.text(i.getTitle(), 14, true, Theme.TEXT), Theme.text(i.getAnswer(), 13, false, Theme.TEXT)));
        body.revalidate();
        body.repaint();
    }
}
