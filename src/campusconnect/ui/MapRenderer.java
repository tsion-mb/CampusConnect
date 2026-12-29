package campusconnect.ui;

import campusconnect.i18n.I18n;
import campusconnect.model.*;
import campusconnect.service.PathNetwork;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Function;

/**
 * Draws the campus from coordinates and the walking network, with zoom and pan.
 * Markers and labels keep a constant screen size so they stay readable.
 */
public final class MapRenderer {
    private final List<CampusLocation> places;
    private final PathNetwork network;
    private final Map<Integer, Point2D> points = new HashMap<>();

    /**
     * Creates a renderer.
     *
     * @param all campus locations; those without coordinates are not drawn
     * @param network walking network
     */
    public MapRenderer(List<CampusLocation> all, PathNetwork network) {
        places = all.stream().filter(CampusLocation::hasCoordinates).toList();
        this.network = network;
    }

    /**
     * Returns where a place was last drawn.
     *
     * @param locationId location id
     * @return the screen point, or null
     */
    public Point2D point(int locationId) { return points.get(locationId); }

    /**
     * Draws the map.
     *
     * @param g graphics
     * @param w width
     * @param h height
     * @param route route to highlight, or null
     * @param selected destination id, or 0
     * @param zoom magnification, 1 shows everything
     * @param pan offset in pixels
     */
    public void draw(Graphics2D g, int w, int h, Route route, int selected, double zoom, Point2D pan) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setClip(new RoundRectangle2D.Double(0, 0, w, h, 22, 22));
        g.setColor(Theme.alpha(Theme.LAND, 225));
        g.fillRect(0, 0, w, h);
        points.clear();
        if (places.isEmpty()) return;
        Function<GeoPoint, Point2D> project = projection(w, h, zoom, pan);
        // A place is drawn where its path point is, so the marker and the route always meet.
        places.forEach(l -> points.put(l.getId(), project.apply(
                Objects.requireNonNullElse(network.point(l.getName()), GeoPoint.of(l)))));

        float grow = (float) Math.sqrt(zoom);
        for (String layer : new String[]{"road", "path"}) {
            for (PathNetwork.Edge e : network.edges()) {
                if (!e.way().equals(layer)) continue;
                Line2D line = new Line2D.Double(project.apply(network.point(e.from())), project.apply(network.point(e.to())));
                if (!e.enabled()) {
                    g.setColor(Theme.MUTED);
                    g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{6, 6}, 0));
                    g.draw(line);
                } else if (layer.equals("road")) {
                    g.setColor(Theme.blend(Theme.LAND, Theme.MARKER, 0.38f));
                    g.setStroke(new BasicStroke(13 * grow, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(line);
                } else {
                    g.setColor(Theme.blend(Theme.LAND, Theme.ACCENT, 0.5f));
                    g.setStroke(new BasicStroke(4 * grow, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(line);
                }
            }
        }
        if (route != null) {
            Path2D walk = new Path2D.Double();
            for (GeoPoint p : route.path()) {
                Point2D q = project.apply(p);
                if (walk.getCurrentPoint() == null) walk.moveTo(q.getX(), q.getY());
                else walk.lineTo(q.getX(), q.getY());
            }
            g.setColor(Theme.CARD);
            g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(walk);
            g.setColor(Theme.ROUTE);
            g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(walk);
        }
        g.setStroke(new BasicStroke(1));

        int startId = route == null ? 0 : route.start().getId();
        List<Rectangle> taken = new ArrayList<>();
        for (CampusLocation l : places) {
            Point2D p = points.get(l.getId());
            boolean target = l.getId() == selected, start = l.getId() == startId, gate = l.getCategory().equals("Gate");
            int r = target || start ? 10 : 6;
            taken.add(new Rectangle((int) p.getX() - r, (int) p.getY() - r, 2 * r, 2 * r));
            Color fill = target ? Theme.ROUTE : start ? Theme.START : gate ? Theme.ACCENT : Theme.MARKER;
            if (target || start) {
                g.setColor(Theme.alpha(fill, 60));
                g.fill(new Ellipse2D.Double(p.getX() - 18, p.getY() - 18, 36, 36));
            }
            Shape marker = gate ? diamond(p, r + 3) : new Ellipse2D.Double(p.getX() - r, p.getY() - r, 2 * r, 2 * r);
            g.setColor(Theme.CARD);
            g.setStroke(new BasicStroke(3));
            g.draw(marker);
            g.setColor(fill);
            g.fill(marker);
            g.setStroke(new BasicStroke(1));
        }
        // Chosen places and gates get the best label positions.
        List<CampusLocation> order = new ArrayList<>(places);
        order.sort(Comparator.comparing(l -> l.getId() == selected || l.getId() == startId ? 0
                : l.getCategory().equals("Gate") ? 1 : 2));
        for (CampusLocation l : order) {
            Point2D p = points.get(l.getId());
            if (p.getX() > 0 && p.getX() < w && p.getY() > 0 && p.getY() < h - 50)
                label(g, I18n.place(l.getName()).replaceAll(" \\(.*\\)$", " *"), p, w, h, taken,
                        l.getId() == selected || l.getCategory().equals("Gate"));
        }
        north(g, w);
        legend(g, w, h);
    }

    /**
     * Maps coordinates to screen pixels, fitting every place at zoom 1.
     *
     * @param w width
     * @param h height
     * @param zoom magnification
     * @param pan offset in pixels
     * @return the projection
     */
    Function<GeoPoint, Point2D> projection(int w, int h, double zoom, Point2D pan) {
        double squeeze = Math.cos(Math.toRadians(places.get(0).getLatitude()));
        double minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
        for (CampusLocation l : places) {
            minX = Math.min(minX, l.getLongitude() * squeeze);
            maxX = Math.max(maxX, l.getLongitude() * squeeze);
            minY = Math.min(minY, l.getLatitude());
            maxY = Math.max(maxY, l.getLatitude());
        }
        double scale = Math.min((w - 140) / Math.max(1e-6, maxX - minX), (h - 130) / Math.max(1e-6, maxY - minY));
        double cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        Function<GeoPoint, Point2D> project = p -> new Point2D.Double(
                w / 2.0 + (p.longitude() * squeeze - cx) * scale * zoom + pan.getX(),
                (h - 50) / 2.0 - (p.latitude() - cy) * scale * zoom + pan.getY());
        return project;
    }

    private static Shape diamond(Point2D p, int r) {
        Path2D d = new Path2D.Double();
        d.moveTo(p.getX(), p.getY() - r);
        d.lineTo(p.getX() + r, p.getY());
        d.lineTo(p.getX(), p.getY() + r);
        d.lineTo(p.getX() - r, p.getY());
        d.closePath();
        return d;
    }

    private static void north(Graphics2D g, int w) {
        g.setColor(Theme.CARD);
        g.fillOval(w - 50, 12, 36, 36);
        g.setColor(Theme.ACCENT);
        g.fillPolygon(new int[]{w - 32, w - 37, w - 27}, new int[]{15, 27, 27}, 3);
        g.setColor(Theme.TEXT);
        g.setFont(Theme.font(12, true));
        g.drawString("N", w - 36, 42);
    }

    /** Tries positions around the marker, moving further out until the text fits. */
    private void label(Graphics2D g, String name, Point2D p, int w, int h, List<Rectangle> taken, boolean strong) {
        g.setFont(Theme.font(11, strong));
        int tw = g.getFontMetrics().stringWidth(name) + 8, th = 16, x = (int) p.getX(), y = (int) p.getY();
        Rectangle chosen = null;
        for (int far = 0; far < 72 && chosen == null; far += 8) {
            int[][] spots = {{x + 11 + far, y - 8}, {x - 11 - tw - far, y - 8}, {x - tw / 2, y - 27 - far},
                    {x - tw / 2, y + 12 + far}, {x + 8 + far, y - 23 - far}, {x + 8 + far, y + 7 + far},
                    {x - 8 - tw - far, y - 23 - far}, {x - 8 - tw - far, y + 7 + far}};
            for (int[] s : spots) {
                Rectangle box = new Rectangle(s[0], s[1], tw, th);
                if (box.x > 2 && box.y > 2 && box.x + tw < w - 2 && box.y + th < h - 52
                        && taken.stream().noneMatch(box::intersects)) {
                    chosen = box;
                    if (far > 0) {
                        g.setColor(Theme.MUTED);
                        g.drawLine(x, y, (int) box.getCenterX(), (int) box.getCenterY());
                    }
                    break;
                }
            }
        }
        if (chosen == null) return;
        taken.add(chosen);
        g.setColor(Theme.alpha(strong ? Theme.TINT : Theme.CARD, 230));
        g.fillRoundRect(chosen.x, chosen.y, tw, th, 8, 8);
        g.setColor(Theme.TEXT);
        g.drawString(name, chosen.x + 4, chosen.y + 12);
    }

    /** Key to markers and lines, with the accuracy note. */
    private void legend(Graphics2D g, int w, int h) {
        g.setColor(Theme.alpha(Theme.CARD, 235));
        g.fillRoundRect(8, h - 50, w - 16, 43, 12, 12);
        String[] keys = {"map.start", "map.dest", "map.gate", "map.other", "map.road", "map.path", "map.route", "map.pending"};
        Color[] colours = {Theme.START, Theme.ROUTE, Theme.ACCENT, Theme.MARKER, Theme.blend(Theme.LAND, Theme.MARKER, 0.38f),
                Theme.blend(Theme.LAND, Theme.ACCENT, 0.5f), Theme.ROUTE, Theme.MUTED};
        g.setFont(Theme.font(10, true));
        int x = 16, y = h - 35;
        for (int i = 0; i < keys.length; i++) {
            String name = I18n.t(keys[i]);
            if (x + 28 + g.getFontMetrics().stringWidth(name) > w - 10) {
                x = 16;
                y += 14;
            }
            g.setColor(colours[i]);
            if (i == 2) g.fill(diamond(new Point2D.Double(x + 5, y - 4), 6));
            else if (i < 4) g.fillOval(x, y - 9, 9, 9);
            else g.fillRoundRect(x, y - 6, 14, i == 4 ? 6 : 3, 3, 3);
            x += i < 4 ? 14 : 18;
            g.setColor(Theme.TEXT);
            g.drawString(name, x, y);
            x += g.getFontMetrics().stringWidth(name) + 12;
        }
        g.setColor(Theme.MUTED);
        g.setFont(Theme.font(9, false));
        g.drawString(I18n.t("map.note"), 16, h - 11);
    }
}
