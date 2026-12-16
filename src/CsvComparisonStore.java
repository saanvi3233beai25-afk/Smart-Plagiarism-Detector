import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** File persistence: used when no JDBC driver is available. Saves the history as CSV. */
public class CsvComparisonStore extends ComparisonStore {
    private final File file;
    private final CsvFiles csv = new CsvFiles();
    private boolean loading;

    public CsvComparisonStore(File file) throws IOException {
        this.file = file;
        if (file.exists()) {
            List<Comparison> rows = new ArrayList<>(csv.read(file));
            Collections.reverse(rows);      // file is newest first, add oldest first
            loading = true;
            addAll(rows);
            loading = false;
        }
    }

    @Override
    protected void changed() {
        if (loading) {
            return;
        }
        try {
            csv.write(findAll(), file);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save history to " + file, e);
        }
    }

    @Override
    public String describe() {
        return "CSV file " + file.getPath();
    }
}
