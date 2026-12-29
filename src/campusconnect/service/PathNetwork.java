package campusconnect.service;

import campusconnect.model.GeoPoint;
import campusconnect.model.Route.Step;
import java.util.*;

/**
 * The walking graph: shortest path (Dijkstra) and directions from the path's own geometry.
 * Two places are connected only if segments connect them.
 */
public final class PathNetwork {
    /**
     * A drawable segment.
     *
     * @param from node code
     * @param to node code
     * @param way "road" or "path"
     * @param enabled false for links not yet confirmed; these are never routed over
     */
    public record Edge(String from, String to, String way, boolean enabled) { }

    private final Map<String, GeoPoint> nodes;
    private final Map<String, List<Edge>> links = new HashMap<>();
    private final List<Edge> edges;

    /**
     * Builds the graph, ignoring edges whose nodes are unknown.
     *
     * @param nodes position of each node code
     * @param all segments
     */
    public PathNetwork(Map<String, GeoPoint> nodes, List<Edge> all) {
        this.nodes = nodes;
        edges = all.stream().filter(e -> nodes.containsKey(e.from()) && nodes.containsKey(e.to())).toList();
        for (Edge e : edges) {
            if (!e.enabled()) continue;
            links.computeIfAbsent(e.from(), k -> new ArrayList<>()).add(e);
            links.computeIfAbsent(e.to(), k -> new ArrayList<>()).add(new Edge(e.to(), e.from(), e.way(), true));
        }
    }

    /**
     * Lists what to draw.
     *
     * @return every segment, including unconfirmed ones
     */
    public List<Edge> edges() { return edges; }

    /**
     * Returns a node position.
     *
     * @param code node code
     * @return its position
     */
    public GeoPoint point(String code) { return nodes.get(code); }

    /**
     * Finds the shortest walk.
     *
     * @param start node code
     * @param end node code
     * @return the edges in walking order, empty if the two are not connected
     */
    public List<Edge> shortest(String start, String end) {
        Map<String, Double> best = new HashMap<>(Map.of(start, 0.0));
        Map<String, Edge> via = new HashMap<>();
        PriorityQueue<Map.Entry<String, Double>> queue = new PriorityQueue<>(Map.Entry.comparingByValue());
        queue.add(Map.entry(start, 0.0));
        while (!queue.isEmpty()) {
            var next = queue.poll();
            if (next.getValue() > best.get(next.getKey())) continue;
            if (next.getKey().equals(end)) break;
            for (Edge e : links.getOrDefault(next.getKey(), List.of())) {
                double d = next.getValue() + GeoCalculator.distance(nodes.get(e.from()), nodes.get(e.to()));
                if (d < best.getOrDefault(e.to(), Double.MAX_VALUE)) {
                    best.put(e.to(), d);
                    via.put(e.to(), e);
                    queue.add(Map.entry(e.to(), d));
                }
            }
        }
        LinkedList<Edge> walk = new LinkedList<>();
        for (Edge e = via.get(end); e != null; e = via.get(e.from())) walk.addFirst(e);
        return walk;
    }

    /**
     * Splits a walk into legs at real turns and road/path changes.
     *
     * @param walk edges in walking order
     * @return the instructions, the first being the start
     */
    public List<Step> steps(List<Edge> walk) {
        if (walk.isEmpty()) return List.of();
        List<GeoPoint> line = new ArrayList<>();
        line.add(nodes.get(walk.get(0).from()));
        walk.forEach(e -> line.add(nodes.get(e.to())));
        List<Step> steps = new ArrayList<>();
        String turn = "start", way = walk.get(0).way();
        double length = 0;
        for (int i = 0; i < walk.size(); i++) {
            length += GeoCalculator.distance(line.get(i), line.get(i + 1));
            if (i == walk.size() - 1) break;
            double change = angle(bearing(along(line, i + 1, -1), line.get(i + 1)),
                    bearing(line.get(i + 1), along(line, i + 1, 1)));
            boolean junction = links.getOrDefault(walk.get(i).to(), List.of()).size() > 2;
            String nextWay = walk.get(i + 1).way();
            boolean turning = Math.abs(change) > (junction ? 40 : 60);
            // Very short legs are drawing detail, not instructions.
            if ((turning || !nextWay.equals(way)) && length >= 12) {
                steps.add(new Step(turn, way, length));
                turn = !turning ? "straight" : change > 0 ? "right" : "left";
                length = 0;
            }
            way = nextWay;
        }
        steps.add(new Step(turn, way, length));
        return steps;
    }

    /** The point about 15 m before (-1) or after (+1) a corner, so tiny wiggles do not count as turns. */
    private static GeoPoint along(List<GeoPoint> line, int corner, int direction) {
        double covered = 0;
        int i = corner;
        while (i + direction >= 0 && i + direction < line.size() && covered < 15) {
            covered += GeoCalculator.distance(line.get(i), line.get(i + direction));
            i += direction;
        }
        return line.get(i);
    }

    private static double bearing(GeoPoint a, GeoPoint b) {
        double east = (b.longitude() - a.longitude()) * Math.cos(Math.toRadians(a.latitude()));
        return Math.toDegrees(Math.atan2(east, b.latitude() - a.latitude()));
    }

    /** Signed change of heading in degrees; positive means to the right. */
    static double angle(double before, double after) { return ((after - before + 540) % 360) - 180; }
}
