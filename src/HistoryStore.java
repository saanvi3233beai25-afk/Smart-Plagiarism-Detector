import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** History storage. Implemented by ComparisonStore (memory/CSV) and JdbcComparisonStore (database). */
public interface HistoryStore extends Repository<Comparison> {

    /** Create: adds rows. The id inside each given row is ignored and a new one is assigned. */
    void addAll(List<Comparison> rows);

    /** Update: changes the note of one row. Returns false if the id does not exist. */
    boolean updateNote(int id, String note);

    /** Where the history is kept (shown to the user). */
    String describe();

    default void saveAll(List<ComparisonResult> results) {
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        addAll(results.stream()
                .map(r -> new Comparison(0, r.getDocumentA(), r.getDocumentB(), r.getSimilarityPercent(),
                        r.getSimilarityLevel(), r.getCommonWords().size(), r.getMatchingPhrases().size(), now, ""))
                .collect(Collectors.toList()));
    }

    default double highestSimilarity() {
        return findAll().stream().mapToDouble(Comparison::getSimilarityPercent).max().orElse(-1);
    }
}
