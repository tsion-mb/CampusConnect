package campusconnect.model;

/**
 * One stored chat line.
 * @param fromUser fromUser
 * @param text the text
 * @param sentAt sentAt
 * @param mapUrl mapUrl
 */
public record ChatMessage(boolean fromUser, String text, String sentAt, String mapUrl) { }
