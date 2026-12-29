package campusconnect.service;

import campusconnect.model.GeoPoint;
import java.util.List;

/** Haversine distance, path length, and walking time. */
public final class GeoCalculator {
    private static final double EARTH_RADIUS_M = 6_371_000;

    private GeoCalculator() { }

    /**
     * Haversine distance between two points.
     * @param a a
     * @param b b
     * @return metres
     */
    public static double distance(GeoPoint a, GeoPoint b) {
        double lat = Math.toRadians(b.latitude() - a.latitude()), lon = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.pow(Math.sin(lat / 2), 2) + Math.cos(Math.toRadians(a.latitude()))
                * Math.cos(Math.toRadians(b.latitude())) * Math.pow(Math.sin(lon / 2), 2);
        return 2 * EARTH_RADIUS_M * Math.asin(Math.sqrt(h));
    }

    /**
     * Sums the distances between consecutive points.
     * @param path points in order
     * @return metres
     */
    public static double length(List<GeoPoint> path) {
        double total = 0;
        for (int i = 1; i < path.size(); i++) total += distance(path.get(i - 1), path.get(i));
        return total;
    }

    /**
     * Converts a distance into walking time.
     * @param metres metres
     * @param metresPerSecond metresPerSecond
     * @return minutes
     */
    public static double minutes(double metres, double metresPerSecond) {
        if (!(metresPerSecond > 0)) throw new IllegalArgumentException("Walking speed must be above zero.");
        return metres / metresPerSecond / 60;
    }
}
