package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import campusconnect.model.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/** The campus map with a start selector, destination list and information panel. */
class MapPanel extends Page {
    private final AppContext app;
    private final DefaultListModel<String> names = new DefaultListModel<>();
    private final JList<String> list = new JList<>(names);
    private final JComboBox<String> from = new JComboBox<>();
    private final JPanel summary = Flex.stack(6);
    private List<CampusLocation> places = new ArrayList<>();
    private MapRenderer renderer;
    private double zoom = 1;
    private final Point2D.Double pan = new Point2D.Double();
    private Point press, last;
    private Route route;
    private int startId, selected;
    private boolean filling;
    private final JComponent plot = new JComponent() {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (renderer != null) renderer.draw(g2, getWidth(), getHeight(), route, selected, zoom, pan);
            g2.dispose();
        }
    };

    MapPanel(AppContext app) {
        this.app = app;
        list.setFont(Theme.font(13, false));
        list.setFixedCellHeight(Theme.px(25));
        list.addListSelectionListener(e -> {
            int i = list.getSelectedIndex();
            if (!filling && !e.getValueIsAdjusting() && i >= 0) route(startId, places.get(i).getId());
        });
        from.setName("from");
        from.addActionListener(e -> {
            if (!filling && from.getSelectedIndex() >= 0)
                route(from.getSelectedIndex() == 0 ? 0 : places.get(from.getSelectedIndex() - 1).getId(), selected);
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { press = last = e.getPoint(); }
            @Override public void mouseDragged(MouseEvent e) {
                pan.x += e.getX() - last.x;
                pan.y += e.getY() - last.y;
                last = e.getPoint();
                plot.repaint();
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (press == null || press.distance(e.getPoint()) > 4) return;
                for (CampusLocation l : places)
                    if (renderer.point(l.getId()) != null && renderer.point(l.getId()).distance(e.getPoint()) < 12)
                        route(startId, l.getId());
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                zoomAt(Math.pow(1.15, -e.getPreciseWheelRotation()), e.getPoint());
            }
        };
        plot.addMouseListener(mouse);
        plot.addMouseMotionListener(mouse);
        plot.addMouseWheelListener(mouse);
        plot.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        JPanel start = new JPanel(new BorderLayout(8, 0));
        start.setOpaque(false);
        JLabel label = new JLabel(I18n.t("map.start"));
        label.setFont(Theme.font(12, true));
        start.add(label, BorderLayout.WEST);
        start.add(from);
        JPanel side = new JPanel(new BorderLayout(0, 8));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(Theme.px(245), 0));
        side.add(start, BorderLayout.NORTH);
        side.add(new JScrollPane(list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER));
        JScrollPane info = Flex.scroll(summary);
        info.setPreferredSize(new Dimension(Theme.px(245), Theme.px(300)));
        side.add(info, BorderLayout.SOUTH);
        add(heading(I18n.t("nav.map"), I18n.t("map.sub")), BorderLayout.NORTH);
        JButton in = Theme.quiet("+", () -> zoomAt(1.3, null)), out = Theme.quiet("\u2013", () -> zoomAt(1 / 1.3, null));
        JButton reset = Theme.quiet(I18n.t("map.reset"), this::resetView);
        in.setName("zoomIn");
        out.setName("zoomOut");
        reset.setName("reset");
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tools.setOpaque(false);
        tools.add(in);
        tools.add(out);
        tools.add(reset);
        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(tools, BorderLayout.NORTH);
        centre.add(plot);
        add(centre);
        add(side, BorderLayout.EAST);
    }

    /** Magnifies about a screen point (the centre when null), between 1x and 6x. */
    private void zoomAt(double factor, Point at) {
        double next = Math.max(1, Math.min(6, zoom * factor)), k = next / zoom;
        double x = at == null ? 0 : at.x - plot.getWidth() / 2.0, y = at == null ? 0 : at.y - (plot.getHeight() - 50) / 2.0;
        pan.x = x - (x - pan.x) * k;
        pan.y = y - (y - pan.y) * k;
        zoom = next;
        if (zoom == 1) pan.setLocation(0, 0);
        plot.repaint();
    }

    /** Zooms so the highlighted route fills the map; "Reset view" shows the whole campus again. */
    private void frameRoute() {
        zoom = 1;
        pan.setLocation(0, 0);
        int w = plot.getWidth(), h = plot.getHeight();
        if (route == null || w < 200 || h < 200) return;
        var project = renderer.projection(w, h, 1, pan);
        java.awt.geom.Rectangle2D box = null;
        for (GeoPoint p : route.path()) {
            Point2D q = project.apply(p);
            if (box == null) box = new java.awt.geom.Rectangle2D.Double(q.getX(), q.getY(), 0, 0);
            else box.add(q);
        }
        zoom = Math.max(1, Math.min(3.5, Math.min((w - 220) / Math.max(1, box.getWidth()),
                (h - 200) / Math.max(1, box.getHeight()))));
        pan.setLocation(-(box.getCenterX() - w / 2.0) * zoom, -(box.getCenterY() - (h - 50) / 2.0) * zoom);
    }

    private void resetView() {
        zoom = 1;
        pan.setLocation(0, 0);
        plot.repaint();
    }

    /**
     * Returns "start:destination" for the back history, or null if nothing is selected.
     *
     * @return "start:destination" for the back history, or null if nothing is selected
     */
    String selection() { return selected == 0 && startId == 0 ? null : startId + ":" + selected; }

    private int index(int id) {
        for (int i = 0; i < places.size(); i++) if (places.get(i).getId() == id) return i;
        return -1;
    }

    private void route(int start, int destination) {
        startId = start;
        selected = destination;
        route = app.navigation.route(startId, destination).orElse(null);
        filling = true;
        from.setSelectedIndex(index(startId) + 1);
        if (index(destination) >= 0) {
            list.setSelectedIndex(index(destination));
            list.ensureIndexIsVisible(index(destination));
        } else list.clearSelection();
        filling = false;
        frameRoute();
        summary.removeAll();
        if (index(destination) < 0) summary.add(Theme.text(I18n.t("map.choose"), 13, false, Theme.MUTED));
        else {
            CampusLocation l = places.get(index(destination));
            JPanel card = Flex.card(Theme.text(I18n.place(l.getName()), 16, true, Theme.TEXT),
                    Theme.text(l.status(), 12, true, Theme.ACCENT));
            if (!l.getStatus().equals("active"))
                card.add(Theme.text(I18n.t("status." + l.getStatus()), 12, true, Theme.DANGER));
            if (route != null) {
                card.add(Theme.text(I18n.t("map.from") + " " + I18n.place(route.start().getName()) + "\n"
                        + route.distanceText() + "\n" + route.timeText(), 14, true, Theme.TEXT));
                card.add(Theme.text(I18n.t("map.route"), 12, false, Theme.MUTED));
                int n = 1;
                StringBuilder steps = new StringBuilder();
                for (Route.Step step : route.steps())
                    steps.append(n++).append(". ").append(campusconnect.service.NavigationService.instruction(step,
                            I18n.place(route.start().getName()))).append('\n');
                card.add(Theme.text(steps.toString().strip(), 12, false, Theme.TEXT));
            } else if (!l.hasCoordinates()) card.add(Theme.text(l.status(), 13, false, Theme.MUTED));
            else if (index(startId) < 0) card.add(Theme.text(I18n.t("map.needstart"), 13, true, Theme.ACCENT));
            else if (startId != destination) card.add(Theme.text(I18n.t("dir.noroute",
                    I18n.place(places.get(index(startId)).getName()), I18n.place(l.getName())), 13, true, Theme.DANGER));
            card.add(Theme.text(l.getDescription(), 12, false, Theme.MUTED));
            summary.add(card);
        }
        summary.revalidate();
        summary.repaint();
        plot.repaint();
    }

    @Override void open(String view) {
        places = app.locations.findAll();
        renderer = new MapRenderer(places, app.navigation.network());
        resetView();
        filling = true;
        names.clear();
        from.removeAllItems();
        from.addItem(I18n.t("map.pick"));
        places.forEach(l -> {
            names.addElement(I18n.place(l.getName()));
            from.addItem(I18n.place(l.getName()));
        });
        filling = false;
        // No default starting place: it comes from the link, or the student picks it here.
        String[] part = view == null ? new String[]{"0", "0"} : view.split(":");
        route(Integer.parseInt(part[0]), Integer.parseInt(part[1]));
        SwingUtilities.invokeLater(() -> {
            frameRoute();
            plot.repaint();
        });
    }
}
