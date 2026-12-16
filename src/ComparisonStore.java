import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** History kept in an ArrayList (newest returned first). Methods are synchronized for the web server. */
public class ComparisonStore implements HistoryStore {
    private final List<Comparison> saved = new ArrayList<>();
    private int nextId = 1;

    @Override
    public synchronized void addAll(List<Comparison> rows) {
        rows.forEach(row -> saved.add(row.withId(nextId++)));
        changed();
    }

    @Override
    public synchronized List<Comparison> findAll() {
        List<Comparison> list = new ArrayList<>(saved);
        Collections.reverse(list);
        return list;
    }

    @Override
    public synchronized boolean updateNote(int id, String note) {
        for (int i = 0; i < saved.size(); i++) {
            if (saved.get(i).getId() == id) {
                saved.set(i, saved.get(i).withNote(note));
                changed();
                return true;
            }
        }
        return false;
    }

    @Override
    public synchronized int deleteByIds(List<Integer> ids) {
        int before = saved.size();
        saved.removeIf(c -> ids.contains(c.getId()));
        changed();
        return before - saved.size();
    }

    @Override
    public synchronized int deleteAll() {
        int deleted = saved.size();
        saved.clear();
        changed();
        return deleted;
    }

    @Override
    public String describe() {
        return "memory only";
    }

    /** Hook for subclasses that write the history somewhere. */
    protected void changed() { }
}
