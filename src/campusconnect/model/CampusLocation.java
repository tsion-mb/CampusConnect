package campusconnect.model;

import campusconnect.i18n.I18n;
import java.util.ArrayList;
import java.util.List;

/** A place on campus. Coordinates are optional and only trusted once verified. */
public class CampusLocation implements Matchable {
    private final int id;
    private final String name, category, department, description, landmarks;
    private final Double latitude, longitude;
    private final boolean verified;
    private final String status;
    private final List<String> aliases;

    /**
     * Creates an active location.
     * @param id database id
     * @param name display name
     * @param category category name
     * @param department department
     * @param description short explanation
     * @param landmarks landmarks
     * @param latitude latitude
     * @param longitude longitude
     * @param verified verified
     * @param aliases aliases
     */
    public CampusLocation(int id, String name, String category, String department, String description,
                          String landmarks, Double latitude, Double longitude, boolean verified,
                          List<String> aliases) {
        this(id, name, category, department, description, landmarks, latitude, longitude, verified, aliases, "active");
    }

    /**
     * Creates a location with a status, validating coordinates.
     * @param id database id
     * @param name display name
     * @param category category name
     * @param department department
     * @param description short explanation
     * @param landmarks landmarks
     * @param latitude latitude
     * @param longitude longitude
     * @param verified verified
     * @param aliases aliases
     * @param status status
     */
    public CampusLocation(int id, String name, String category, String department, String description,
                          String landmarks, Double latitude, Double longitude, boolean verified,
                          List<String> aliases, String status) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required.");
        if (category == null || category.isBlank()) throw new IllegalArgumentException("Category is required.");
        if ((latitude == null) != (longitude == null))
            throw new IllegalArgumentException("Enter both latitude and longitude, or neither.");
        if (latitude != null && !(Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180))
            throw new IllegalArgumentException("Coordinates are out of range.");
        if (verified && latitude == null)
            throw new IllegalArgumentException("A location needs coordinates before it can be verified.");
        this.id = id;
        this.name = name.trim();
        this.category = category.trim();
        this.department = department == null ? "" : department.trim();
        this.description = description == null ? "" : description.trim();
        this.landmarks = landmarks == null ? "" : landmarks.trim();
        this.latitude = latitude;
        this.longitude = longitude;
        this.verified = verified;
        this.aliases = List.copyOf(aliases);
        this.status = status;
    }

    /**
     * Returns the database id.
     * @return the id
     */
    public int getId() { return id; }
    /**
     * Returns the stored name.
     * @return the name
     */
    public String getName() { return name; }
    /**
     * Returns the category.
     * @return the category
     */
    @Override public String getTitle() { return name; }
    public String getCategory() { return category; }
    /**
     * Returns the department using this place.
     * @return the department, possibly empty
     */
    public String getDepartment() { return department; }
    /**
     * Returns the description.
     * @return the description
     */
    public String getDescription() { return description; }
    /**
     * Returns nearby landmarks.
     * @return the landmarks, possibly empty
     */
    public String getLandmarks() { return landmarks; }
    /**
     * Returns the latitude.
     * @return degrees, or null
     */
    public Double getLatitude() { return latitude; }
    /**
     * Returns the longitude.
     * @return degrees, or null
     */
    public Double getLongitude() { return longitude; }
    /**
     * Tells whether the position was checked on site.
     * @return true if verified
     */
    public boolean isVerified() { return verified; }
    /**
     * Tells whether a position is recorded.
     * @return true if coordinates exist
     */
    public boolean hasCoordinates() { return latitude != null; }
    /**
     * Returns other names for the place.
     * @return the aliases
     */
    public List<String> getAliases() { return aliases; }

    /**
     * Returns the operating status.
     * @return active, under construction or unavailable
     */
    public String getStatus() { return status; }

    /**
     * Describes how trustworthy the position is, in the current language.
     * @return the label
     */
    public String status() {
        if (!hasCoordinates()) return I18n.t("status.none");
        return I18n.t(verified ? "status.verified" : "status.sample");
    }

    @Override public List<String> searchTerms() {
        List<String> terms = new ArrayList<>(aliases);
        terms.add(name);
        return terms;
    }
}
