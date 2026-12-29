package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.data.ContentRepository;
import campusconnect.data.ContentRepository.Row;
import campusconnect.i18n.I18n;
import campusconnect.model.InformationItem;
import java.awt.*;
import java.io.File;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;

/** One Academics section: a searchable department list, and each department with its programs. */
class AcademicsPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel body;

    AcademicsPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        body = scrollingBody();
    }

    private static String name(Row d) { return I18n.data("dept." + d.get("code"), d.get("name")); }

    /**
     * A department's programs: the academic records that carry its name. That shared name is the
     * only link the database holds, so nothing else is assumed to belong to a department.
     */
    private List<InformationItem> programs(Row department) {
        return app.information.getAllInformation().stream()
                .filter(i -> i.getCategory().equals("Academic") && i.getTitle().equalsIgnoreCase(department.get("name")))
                .toList();
    }

    @Override void open(String view) {
        body.removeAll();
        List<Row> all = app.content.all(ContentRepository.Table.DEPARTMENTS);
        var chosen = all.stream().filter(d -> ("dept:" + d.get("code")).equals(view)).findFirst();
        if (chosen.isPresent()) department(chosen.get());
        else list(all);
        body.revalidate();
        body.repaint();
    }

    private void list(List<Row> all) {
        body.add(heading(I18n.t("nav.academics"), I18n.t("ac.sub")));
        JTextField search = Theme.field(I18n.t("ac.search"));
        search.setName("academicSearch");
        body.add(search);
        JPanel grid = Flex.grid(Theme.px(250), 14);
        body.add(grid);
        Runnable fill = () -> {
            grid.removeAll();
            String typed = search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            for (Row d : all) {
                String text = name(d) + " " + d.get("name") + " " + d.get("description") + " "
                        + String.join(" ", programs(d).stream().map(InformationItem::getTitle).toList());
                if (!text.toLowerCase(java.util.Locale.ROOT).contains(typed)) continue;
                JButton open = Theme.quiet(I18n.t("ac.open"), () -> frame.show("academics", "dept:" + d.get("code")));
                open.setName("dept:" + d.get("code"));
                grid.add(Flex.card(new Art(d.get("code"), 130), Theme.text(name(d), 16, true, Theme.TEXT), open));
            }
            if (grid.getComponentCount() == 0)
                grid.add(Theme.text(I18n.t(all.isEmpty() ? "ac.empty" : "dirp.none"), 14, false, Theme.MUTED));
            grid.revalidate();
            body.revalidate();
            body.repaint();
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { fill.run(); }
            public void removeUpdate(DocumentEvent e) { fill.run(); }
            public void changedUpdate(DocumentEvent e) { fill.run(); }
        });
        fill.run();
        body.add(Theme.text(I18n.t("ac.illus"), 12, false, Theme.MUTED));
    }

    private void department(Row d) {
        String key = "dept." + d.get("code");
        JButton all = Theme.link("\u2039  " + I18n.t("ac.all"), () -> frame.show("academics"));
        all.setName("allDepartments");
        body.add(all);
        body.add(new Art(d.get("code"), 210));
        body.add(Theme.text(name(d), 25, true, Theme.TEXT));
        JPanel about = Flex.card(Theme.text(I18n.data(key + ".d", d.get("description")), 15, false, Theme.TEXT),
                Theme.link(d.get("source"), () -> Theme.open(this, d.get("source"))));
        body.add(about);
        body.add(Theme.text(I18n.t("ac.programs"), 17, true, Theme.TEXT));
        List<InformationItem> programs = programs(d);
        if (programs.isEmpty()) body.add(Theme.text(I18n.t("ac.noprograms"), 14, false, Theme.MUTED));
        for (InformationItem p : programs) {
            String answer = I18n.amharic() ? app.information.amharicAnswer(p.getId()).orElse(p.getAnswer()) : p.getAnswer();
            JPanel card = Flex.card(Theme.text(I18n.amharic() && p.getTitle().equalsIgnoreCase(d.get("name")) ? name(d)
                    : p.getTitle(), 15, true, Theme.TEXT), Theme.text(answer, 14, false, Theme.TEXT));
            // The department card above already links its own source.
            if (!p.getSource().equals(d.get("source")))
                card.add(Theme.text(I18n.t("chat.source") + ": " + p.getSource(), 12, false, Theme.MUTED));
            body.add(card);
        }
        body.add(Theme.text(I18n.t("ac.illus"), 12, false, Theme.MUTED));
    }

    /**
     * Department picture: a photo from database/images/&lt;code&gt;.jpg (or .png) if the team adds one,
     * otherwise a drawn subject illustration.
     */
    private static final class Art extends JComponent {
        private final String code;
        private final Image photo;

        Art(String code, int height) {
            this.code = code;
            File jpg = new File("database/images/" + code + ".jpg"), png = new File("database/images/" + code + ".png");
            File found = jpg.exists() ? jpg : png.exists() ? png : null;
            photo = found == null ? null : new ImageIcon(found.getPath()).getImage();
            setPreferredSize(new Dimension(200, height));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = Theme.smooth(graphics);
            int w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2, r = h / 3;
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 16, 16));
            g.setColor(Theme.TINT);
            g.fillRect(0, 0, w, h);
            if (photo != null) {
                double s = Math.max((double) w / photo.getWidth(null), (double) h / photo.getHeight(null));
                int pw = (int) (photo.getWidth(null) * s), ph = (int) (photo.getHeight(null) * s);
                g.drawImage(photo, (w - pw) / 2, (h - ph) / 2, pw, ph, null);
                g.dispose();
                return;
            }
            g.setColor(Theme.ACCENT);
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (code) {
                case "ee" -> {
                    g.drawPolygon(new int[]{cx + 8, cx - 18, cx - 2, cx - 8, cx + 18, cx + 2},
                            new int[]{cy - r, cy + 6, cy + 6, cy + r, cy - 6, cy - 6}, 6);
                    for (int side : new int[]{-1, 1}) {
                        g.drawLine(cx + side * 30, cy, cx + side * 80, cy);
                        g.drawLine(cx + side * 55, cy, cx + side * 55, cy - 25);
                        g.fillOval(cx + side * 80 - 6, cy - 6, 12, 12);
                        g.fillOval(cx + side * 55 - 6, cy - 31, 12, 12);
                    }
                }
                case "ai" -> {
                    int[][] layers = {{-60, -24, 24}, {0, -36, 0, 36}, {60, -18, 18}};
                    for (int l = 0; l < 2; l++)
                        for (int i = 1; i < layers[l].length; i++)
                            for (int j = 1; j < layers[l + 1].length; j++)
                                g.drawLine(cx + layers[l][0], cy + layers[l][i] * r / 40, cx + layers[l + 1][0], cy + layers[l + 1][j] * r / 40);
                    for (int[] layer : layers)
                        for (int i = 1; i < layer.length; i++) g.fillOval(cx + layer[0] - 8, cy + layer[i] * r / 40 - 8, 16, 16);
                }
                case "me" -> {
                    for (int[] gear : new int[][]{{cx - r / 2, cy, r * 2 / 3}, {cx + r * 3 / 5, cy + r / 4, r / 2}}) {
                        g.drawOval(gear[0] - gear[2], gear[1] - gear[2], 2 * gear[2], 2 * gear[2]);
                        g.drawOval(gear[0] - gear[2] / 3, gear[1] - gear[2] / 3, gear[2] * 2 / 3, gear[2] * 2 / 3);
                        for (int t = 0; t < 8; t++) {
                            double a = t * Math.PI / 4;
                            g.drawLine((int) (gear[0] + Math.cos(a) * gear[2]), (int) (gear[1] + Math.sin(a) * gear[2]),
                                    (int) (gear[0] + Math.cos(a) * (gear[2] + 9)), (int) (gear[1] + Math.sin(a) * (gear[2] + 9)));
                        }
                    }
                }
                case "bio" -> {
                    for (int x = -80; x < 80; x += 4) {
                        int y = (int) (Math.sin(x / 22.0) * r * 0.8), ny = (int) (Math.sin((x + 4) / 22.0) * r * 0.8);
                        g.drawLine(cx + x, cy + y, cx + x + 4, cy + ny);
                        g.drawLine(cx + x, cy - y, cx + x + 4, cy - ny);
                        if (x % 16 == 0) g.drawLine(cx + x, cy + y, cx + x, cy - y);
                    }
                }
                case "space" -> {
                    g.fillOval(cx - r / 2, cy - r / 2, r, r);
                    g.rotate(-0.4, cx, cy);
                    g.drawOval(cx - r * 2, cy - r / 2, r * 4, r);
                    g.fillOval(cx + r * 2 - 9, cy - 9, 16, 16);
                }
                default -> {
                    for (int i = 0; i < 3; i++) {
                        g.drawOval(cx - r * 3 / 2, cy - r / 2, r * 3, r);
                        g.rotate(Math.PI / 3, cx, cy);
                    }
                    g.fillOval(cx - 9, cy - 9, 18, 18);
                }
            }
            g.dispose();
        }
    }
}
