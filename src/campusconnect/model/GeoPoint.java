package campusconnect.model;

/**
 * A latitude and longitude in degrees.
 * @param latitude latitude
 * @param longitude longitude
 */
public record GeoPoint(double latitude, double longitude) {
    /**
     * Takes the position of a location that has coordinates.
     * @param l the location
     * @return the point
     */
    public static GeoPoint of(CampusLocation l) { return new GeoPoint(l.getLatitude(), l.getLongitude()); }
}
