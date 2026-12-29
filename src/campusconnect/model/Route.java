package campusconnect.model;

import campusconnect.i18n.I18n;
import java.util.List;

/**
 * A walking route along the mapped network.
 *
 * @param start starting place
 * @param destination destination place
 * @param path points walked, in order
 * @param routeMetres length along the path
 * @param straightMetres direct distance, kept only for comparison
 * @param minutes estimated walking time
 * @param steps turn-by-turn instructions
 */
public record Route(CampusLocation start, CampusLocation destination, List<GeoPoint> path,
                    double routeMetres, double straightMetres, double minutes, List<Step> steps) {

    /**
     * One leg of a route.
     *
     * @param turn "start", "left", "right" or "straight"
     * @param way "road" or "path"
     * @param metres length of the leg
     */
    public record Step(String turn, String way, double metres) { }

    /**
     * Describes the length.
     *
     * @return the rounded route distance in words
     */
    public String distanceText() { return I18n.t("dir.about", Math.round(routeMetres)); }

    /**
     * Describes the duration.
     *
     * @return the walking time as a rounded range in words
     */
    public String timeText() {
        int low = Math.max(1, (int) Math.floor(minutes)), high = Math.max(1, (int) Math.ceil(minutes));
        return I18n.t("dir.min", low == high ? String.valueOf(low) : low + "\u2013" + high);
    }
}
