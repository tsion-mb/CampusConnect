package campusconnect.service;

import campusconnect.data.*;
import campusconnect.i18n.I18n;
import campusconnect.model.*;
import java.util.*;

/** Builds routes from saved waypoints or an illustrative bend, and writes the directions. */
public class NavigationService {
    private final DatabaseConnection db;
    private final LocationRepository locations;
    private final ContentRepository content;

    /**
     * Creates the service.
     * @param db database to use
     * @param l the location
     * @param r the calendar row
     */
    public NavigationService(DatabaseConnection db, LocationRepository l, ContentRepository c) {
        this.db = db;
        locations = l;
        content = c;
    }

    private String setting(String key, String fallback) {
        return db.query("SELECT value FROM settings WHERE key=?", r -> r.getString(1), key)
                .stream().findFirst().orElse(fallback);
    }

    /**
     * Returns the assumed walking speed.
     * @return metres per second
     */
    public double walkingSpeed() { return Double.parseDouble(setting("walking_speed_mps", "1.0")); }

    /**
     * Saves a new walking speed between 0.3 and 3 m/s.
     * @param v v
     */
    public void setWalkingSpeed(double v) {
        if (!(v >= 0.3 && v <= 3)) throw new IllegalArgumentException("Enter a speed from 0.3 to 3 metres per second.");
        db.update("INSERT OR REPLACE INTO settings VALUES('walking_speed_mps',?)", String.valueOf(v));
    }

    /**
     * Reads the walking network from the database.
     *
     * @return the network, with facility nodes at their location's current coordinates
     */
    public PathNetwork network() {
        Map<Integer, CampusLocation> byId = new HashMap<>();
        locations.findAll().forEach(l -> byId.put(l.getId(), l));
        Map<String, GeoPoint> nodes = new HashMap<>();
        for (var n : content.all(ContentRepository.Table.NODES)) {
            // A facility node normally sits at its location; its own coordinates, if given, take priority.
            if (!n.get("location_id").isEmpty() && n.get("latitude").isEmpty()) {
                CampusLocation l = byId.get(Integer.parseInt(n.get("location_id")));
                if (l != null && l.hasCoordinates()) nodes.put(n.get("code"), GeoPoint.of(l));
            } else nodes.put(n.get("code"), new GeoPoint(Double.parseDouble(n.get("latitude")),
                    Double.parseDouble(n.get("longitude"))));
        }
        return new PathNetwork(nodes, content.all(ContentRepository.Table.PATHS).stream()
                .map(p -> new PathNetwork.Edge(p.get("from_code"), p.get("to_code"), p.get("kind"),
                        p.get("enabled").equals("yes"))).toList());
    }

    private String nodeOf(int locationId) {
        return content.all(ContentRepository.Table.NODES).stream()
                .filter(n -> n.get("location_id").equals(String.valueOf(locationId)))
                .map(n -> n.get("code")).findFirst().orElse(null);
    }

    /**
     * Builds the route between two places along mapped paths only.
     *
     * @param startId starting location id
     * @param destinationId destination location id
     * @return the route, empty if the paths do not connect the two
     */
    public Optional<Route> route(int startId, int destinationId) {
        CampusLocation start = locations.findById(startId).orElse(null), end = locations.findById(destinationId).orElse(null);
        String from = nodeOf(startId), to = nodeOf(destinationId);
        if (start == null || end == null || from == null || to == null || startId == destinationId
                || !start.hasCoordinates() || !end.hasCoordinates()) return Optional.empty();
        PathNetwork network = network();
        var walk = network.shortest(from, to);
        if (walk.isEmpty()) return Optional.empty();
        List<GeoPoint> path = new ArrayList<>();
        path.add(network.point(from));
        walk.forEach(e -> path.add(network.point(e.to())));
        double metres = GeoCalculator.length(path);
        return Optional.of(new Route(start, end, path, metres,
                GeoCalculator.distance(network.point(from), network.point(to)),
                GeoCalculator.minutes(metres, walkingSpeed()), network.steps(walk)));
    }

    /**
     * Creates the map link for a destination.
     * @param startId where the student is, or 0 if unknown
     * @param destinationId destination location id
     * @return the link, or null if the destination cannot be shown
     */
    public String linkTo(int startId, int destinationId) {
        boolean mappable = locations.findById(destinationId).map(CampusLocation::hasCoordinates).orElse(false);
        return mappable ? "nav:" + startId + ":" + destinationId : null;
    }

    private static ChatbotService.Reply clarify(String text) { return new ChatbotService.Reply(text, null, true); }

    private static String names(List<CampusLocation> list) {
        return String.join(", ", list.stream().map(l -> I18n.place(l.getName())).toList());
    }

    /**
     * Answers a directions question. Starting places are read beforehand by {@link StartParser}.
     *
     * @param question the words asked, without the starting place
     * @param all all campus locations
     * @param trip what this conversation knows
     * @return empty when no place is named
     */
    Optional<ChatbotService.Reply> answer(String question, List<CampusLocation> all, Trip trip) {
        var destinations = DestinationResolver.find(question, all);
        if (destinations.isEmpty()) {
            // "How do I get to the moon?" should not be guessed.
            if (question.toLowerCase(Locale.ROOT).matches(".*\\b(get to|go to|way to|directions|route|take me|navigate)\\b.*"))
                return Optional.of(clarify(I18n.t("dir.unknown")));
            return Optional.empty();
        }
        if (destinations.size() > 1) {
            trip.choosing = true;
            trip.waiting = false;
            return Optional.of(clarify(I18n.t("dir.which", names(destinations))));
        }
        return Optional.of(to(destinations.get(0), trip));
    }

    /** Directions to one place from wherever the trip says the student is, or a request for that. */
    ChatbotService.Reply to(CampusLocation end, Trip trip) {
        trip.destination = end.getId();
        trip.waiting = false;
        if (!end.hasCoordinates()) return clarify(I18n.t("dir.noloc", I18n.place(end.getName())));
        String warning = end.getStatus().equals("active") ? "" : "\n" + I18n.t("dir.status", I18n.t("status." + end.getStatus()));
        Optional<CampusLocation> start = trip.start == null ? Optional.empty() : locations.findById(trip.start);
        if (start.isEmpty() || !start.get().hasCoordinates()) {
            trip.waiting = true;
            String ask = (trip.unclearStart ? I18n.t("dir.startunknown") + "\n" : "") + I18n.t("dir.where");
            return new ChatbotService.Reply("**📍 " + I18n.t("dir.destination") + ": " + I18n.place(end.getName()) + "**\n"
                    + end.getDescription() + warning + "\n\n" + ask, "ask:" + end.getId(), true);
        }
        if (start.get().getId() == end.getId())
            return new ChatbotService.Reply("**" + I18n.place(end.getName()) + "**\n" + I18n.t("dir.here")
                    + warning, "nav:0:" + end.getId(), true);
        String link = "nav:" + start.get().getId() + ":" + end.getId();
        Optional<Route> r = route(start.get().getId(), end.getId());
        if (r.isEmpty())
            return new ChatbotService.Reply(I18n.t("dir.noroute", I18n.place(start.get().getName()),
                    I18n.place(end.getName())) + warning, link, true);
        return new ChatbotService.Reply(directions(r.get()) + warning, link, true);
    }

    /**
     * Words one leg of a route.
     *
     * @param step the leg
     * @param from display name of the starting place
     * @return the instruction, with the length rounded to 5 m
     */
    public static String instruction(Route.Step step, String from) {
        return I18n.t("step." + step.turn(), I18n.t("way." + step.way()), Math.max(5, Math.round(step.metres() / 5) * 5), from);
    }

    /** Turn-by-turn text built from the legs of the route. */
    static String directions(Route r) {
        String from = I18n.place(r.start().getName()), to = I18n.place(r.destination().getName());
        StringBuilder out = new StringBuilder("**📍 " + I18n.t("dir.destination") + ": " + to + "**\n"
                + I18n.t("dir.start") + ": " + from + "\n\n" + I18n.t("dir.heading") + ":\n");
        int i = 1;
        for (Route.Step step : r.steps()) out.append(i++).append(". ").append(instruction(step, from)).append('\n');
        out.append(i).append(". ").append(I18n.t("dir.arrive", to)).append('\n');
        return out.append('\n').append(I18n.t("dir.distance")).append(": ").append(r.distanceText())
                .append('\n').append(I18n.t("dir.time")).append(": ").append(r.timeText())
                .append('\n').append(I18n.t("dir.sample")).toString();
    }
}
