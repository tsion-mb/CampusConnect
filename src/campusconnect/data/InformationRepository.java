package campusconnect.data;

import campusconnect.model.InformationItem;
import java.util.List;
import java.util.Optional;

/** CRUD for information records. */
public class InformationRepository {
    private final DatabaseConnection db;

    /**
     * Creates the repository.
     * @param db database to use
     */
    public InformationRepository(DatabaseConnection db) { this.db = db; }

    private static final DatabaseConnection.RowMapper<InformationItem> MAP = r -> {
        InformationItem i = InformationItem.of(r.getString("category"), r.getInt("id"), r.getString("title"),
                r.getString("keywords"), r.getString("answer"), r.getString("source"));
        int location = r.getInt("location_id");
        if (!r.wasNull()) i.setLocationId(location);
        return i;
    };

    /**
     * Inserts a record and sets its id.
     * @param i information repository
     * @return the new id
     */
    public int addInformation(InformationItem i) {
        int id = db.insert("INSERT INTO information(title,keywords,answer,category,source,location_id) VALUES(?,?,?,?,?,?)",
                i.getTitle(), i.getKeywords(), i.getAnswer(), i.getCategory(), i.getSource(), i.getLocationId());
        i.setId(id);
        return id;
    }

    /**
     * Updates a record.
     * @param id database id
     * @param i information repository
     * @return true if it existed
     */
    public boolean updateInformation(int id, InformationItem i) {
        return db.update("UPDATE information SET title=?,keywords=?,answer=?,category=?,source=?,location_id=? WHERE id=?",
                i.getTitle(), i.getKeywords(), i.getAnswer(), i.getCategory(), i.getSource(), i.getLocationId(), id) == 1;
    }

    /**
     * Reads the Amharic answer an administrator supplied.
     * @param id database id
     * @return the answer, if any
     */
    public Optional<String> amharicAnswer(int id) {
        return db.query("SELECT answer_am FROM information WHERE id=?", r -> r.getString(1), id)
                .stream().filter(a -> a != null && !a.isBlank()).findFirst();
    }

    /**
     * Stores or clears the Amharic answer.
     * @param id database id
     * @param answer answer text
     */
    public void setAmharicAnswer(int id, String answer) {
        db.update("UPDATE information SET answer_am=? WHERE id=?", answer.trim(), id);
    }

    /**
     * Deletes a record.
     * @param id database id
     * @return true if it existed
     */
    public boolean deleteInformation(int id) {
        return db.update("DELETE FROM information WHERE id=?", id) == 1;
    }

    /**
     * Reads every record.
     * @return records ordered by category
     */
    public List<InformationItem> getAllInformation() {
        return db.query("SELECT * FROM information ORDER BY category, id", MAP);
    }

    /**
     * Looks up one record.
     * @param id database id
     * @return the record, if found
     */
    public Optional<InformationItem> findById(int id) {
        return db.query("SELECT * FROM information WHERE id=?", MAP, id).stream().findFirst();
    }
}
