package campusconnect.data;

/** Unchecked wrapper carrying a message that is safe to show to the user. */
public class DataException extends RuntimeException {
    /**
     * Wraps a failure with a message safe to show.
     * @param message message
     * @param cause cause
     */
    public DataException(String message, Throwable cause) { super(message, cause); }
}
