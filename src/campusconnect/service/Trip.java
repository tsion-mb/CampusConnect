package campusconnect.service;

/**
 * What one conversation knows about the student's journey. Held in memory only, so a location is
 * never carried into another conversation or a later run of the application.
 */
public final class Trip {
    /** Where the student said they are, or null if unknown. */
    Integer start;
    /** The last destination asked about, or null. */
    Integer destination;
    /** True after the assistant asked where the student is. */
    boolean waiting;
    /** True after the assistant asked which of several destinations was meant. */
    boolean choosing;
    /** True when the student named a starting place that could not be matched to one location. */
    boolean unclearStart;
}
