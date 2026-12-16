
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * CSV import and export for comparison history.
 */
public class CsvFiles {

    static final String HEADER =
        "id,documentA,documentB,similarity,level,commonWords,phrases,createdAt,note";

    // Export history into CSV format
    public String toCsv(List<Comparison> rows) {

        String data = rows.stream()
            .map(c -> Stream.of(
                c.getId(),
                c.getDocumentA(),
                c.getDocumentB(),
                c.getSimilarityPercent(),
                c.getLevel(),
                c.getCommonWordCount(),
                c.getPhraseCount(),
                c.getCreatedAt(),
                c.getNote()
            )
            .map(value -> escape(String.valueOf(value)))
            .collect(Collectors.joining(",")))
            .collect(Collectors.joining("\n"));

        return HEADER + "\n" + data + (rows.isEmpty() ? "" : "\n");
    }

    // Write CSV file
    public void write(List<Comparison> rows, File file)
            throws IOException {

        File folder = file.getAbsoluteFile().getParentFile();

        if (folder != null && !folder.exists()) {
            if (!folder.mkdirs()) {
                throw new IOException("Cannot create folder " + folder);
            }
        }

        try (Writer out = new FileWriter(file, StandardCharsets.UTF_8)) {
            out.write(toCsv(rows));
        }
    }

    // Read CSV file
    public List<Comparison> read(File file) throws IOException {

        try (Reader in = new FileReader(file, StandardCharsets.UTF_8)) {
            return parse(in);
        }
    }

    // Parse CSV text received from frontend
    public List<Comparison> parseText(String text) throws IOException {

        return parse(new StringReader(text));
    }

    // Validate and parse all CSV records
    private List<Comparison> parse(Reader in) throws IOException {

        List<List<String>> records = records(in);

        if (records.isEmpty()) {
            throw new IOException("CSV file is empty");
        }

        String header = String.join(",", records.get(0))
            .replace("\uFEFF", "");

        if (!HEADER.equals(header)) {
            throw new IOException(
                "Invalid CSV header. Expected: " + HEADER
            );
        }

        List<Comparison> rows = new ArrayList<>();

        for (int i = 1; i < records.size(); i++) {

            List<String> f = records.get(i);

            // Skip completely empty lines
            if (f.size() == 1 && f.get(0).trim().isEmpty()) {
                continue;
            }

            try {

                if (f.size() != 9) {
                    throw new IllegalArgumentException(
                        "Expected 9 columns"
                    );
                }

                int id = Integer.parseInt(f.get(0));

                double percent = Double.parseDouble(f.get(3));

                if (percent < 0 || percent > 100) {
                    throw new IllegalArgumentException(
                        "Similarity must be between 0 and 100"
                    );
                }

                int commonWords = Integer.parseInt(f.get(5));
                int phrases = Integer.parseInt(f.get(6));

                rows.add(new Comparison(
                    id,
                    f.get(1),
                    f.get(2),
                    percent,
                    f.get(4),
                    commonWords,
                    phrases,
                    f.get(7),
                    f.get(8)
                ));

            } catch (IllegalArgumentException e) {

                throw new IOException(
                    "Invalid CSV record " + (i + 1) +
                    ": " + e.getMessage()
                );
            }
        }

        return rows;
    }

    // Escape CSV values safely
    private String escape(String value) {

        String v = value;

        if (!v.isEmpty() &&
            "=+-@'".indexOf(v.charAt(0)) >= 0) {

            v = "'" + v;
        }

        if (v.matches("(?s).*[,\"\r\n].*")) {

            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }

        return v;
    }

    // Read CSV records, including quoted commas and newlines
    private List<List<String>> records(Reader in)
            throws IOException {

        List<List<String>> records = new ArrayList<>();

        List<String> record = new ArrayList<>();

        StringBuilder field = new StringBuilder();
        StringBuilder all = new StringBuilder();

        char[] chunk = new char[4096];

        for (int n; (n = in.read(chunk)) != -1;) {
            all.append(chunk, 0, n);
        }

        boolean quoted = false;

        for (int i = 0; i < all.length(); i++) {

            char c = all.charAt(i);

            if (quoted) {

                if (c != '"') {
                    field.append(c);

                } else if (
                    i + 1 < all.length() &&
                    all.charAt(i + 1) == '"'
                ) {
                    field.append('"');
                    i++;

                } else {
                    quoted = false;
                }

            } else if (c == '"') {

                quoted = true;

            } else if (c == ',') {

                record.add(field.toString());
                field.setLength(0);

            } else if (c == '\n') {

                record.add(field.toString());
                field.setLength(0);

                records.add(record);
                record = new ArrayList<>();

            } else if (c != '\r') {

                field.append(c);
            }
        }

        if (quoted) {
            throw new IOException(
                "Invalid CSV: quote is not closed"
            );
        }

        if (field.length() > 0 || !record.isEmpty()) {

            record.add(field.toString());
            records.add(record);
        }

        return records;
    }
}

