package campusconnect.data;

import campusconnect.model.ChatMessage;
import java.util.List;

/** Conversation history and the unanswered-question queue. */
public class ConversationRepository {
    private final DatabaseConnection db;

    /**
     * Creates the repository.
     * @param db database to use
     */
    public ConversationRepository(DatabaseConnection db) { this.db = db; }

    /**
     * Conversation list entry.
     * @param id database id
     * @param title record title
     * @param startedAt startedAt
     */
    public record Summary(int id, String title, String startedAt) { }
    /**
     * A question that had no answer.
     * @param id database id
     * @param question the words asked
     * @param times times
     * @param lastAsked lastAsked
     */
    public record Unanswered(int id, String question, int times, String lastAsked) { }

    /**
     * Starts a conversation titled after its first question.
     * @param firstQuestion firstQuestion
     * @return the new id
     */
    public int start(String firstQuestion) {
        String t = firstQuestion.length() > 60 ? firstQuestion.substring(0, 57) + "..." : firstQuestion;
        return db.insert("INSERT INTO conversations(title,started_at) VALUES(?,?)", t, now());
    }

    /** Timestamps are stored in Ethiopian local time. */
    private static String now() {
        return java.time.LocalDateTime.now(java.time.ZoneId.of("Africa/Addis_Ababa"))
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * Stores one message with an Ethiopian-time timestamp.
     * @param conversation conversation id, or 0 to start one
     * @param fromUser fromUser
     * @param text the text
     * @param mapUrl mapUrl
     */
    public void addMessage(int conversation, boolean fromUser, String text, String mapUrl) {
        db.update("INSERT INTO messages(conversation_id,from_user,body,map_url,sent_at) VALUES(?,?,?,?,?)",
                conversation, fromUser ? 1 : 0, text, mapUrl, now());
    }

    /**
     * Reads a conversation in order.
     * @param conversation conversation id, or 0 to start one
     * @return its messages
     */
    public List<ChatMessage> messages(int conversation) {
        return db.query("SELECT * FROM messages WHERE conversation_id=? ORDER BY id", r -> new ChatMessage(
                r.getInt("from_user") == 1, r.getString("body"), r.getString("sent_at"), r.getString("map_url")),
                conversation);
    }

    /**
     * Lists the newest conversations.
     * @param limit limit
     * @return summaries, newest first
     */
    public List<Summary> recent(int limit) {
        return db.query("SELECT * FROM conversations ORDER BY id DESC LIMIT ?",
                r -> new Summary(r.getInt("id"), r.getString("title"), r.getString("started_at")), limit);
    }

    /**
     * Deletes a conversation and its messages.
     * @param id database id
     */
    public void delete(int id) { db.update("DELETE FROM conversations WHERE id=?", id); }

    /**
     * Finds questions asked more than once.
     * @param limit limit
     * @return the most frequent questions
     */
    public List<String> popularQuestions(int limit) {
        return db.query("SELECT body FROM messages WHERE from_user=1 GROUP BY lower(body) HAVING count(*)>1 "
                + "ORDER BY count(*) DESC LIMIT ?", r -> r.getString(1), limit);
    }

    /**
     * Records or counts an unanswered question.
     * @param question the words asked
     */
    public void logUnanswered(String question) {
        db.update("INSERT INTO unanswered_questions(question) VALUES(?) ON CONFLICT(question) DO UPDATE SET "
                + "times_asked=times_asked+1, last_asked=datetime('now','localtime')", question.trim());
    }

    /**
     * Lists unanswered questions.
     * @return most frequent first
     */
    public List<Unanswered> unanswered() {
        return db.query("SELECT * FROM unanswered_questions ORDER BY times_asked DESC, id DESC", r -> new Unanswered(
                r.getInt("id"), r.getString("question"), r.getInt("times_asked"), r.getString("last_asked")));
    }

    /**
     * Removes a question from the unanswered list.
     * @param id database id
     */
    public void dismiss(int id) { db.update("DELETE FROM unanswered_questions WHERE id=?", id); }
}
