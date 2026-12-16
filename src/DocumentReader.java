import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Validates and reads TXT files.
 * Every problem (missing file, wrong format, empty file) is reported
 * with an IOException carrying a clear message the GUI can show to the user.
 */
public class DocumentReader {

    /** Returns true if the file exists, is a normal file and ends with .txt */
    public boolean isValidTextFile(File file) {
        return file != null
                && file.exists()
                && file.isFile()
                && file.getName().toLowerCase().endsWith(".txt");
    }

    /**
     * Reads the whole file and returns its text.
     * @throws IOException if the file is invalid, unreadable or empty
     */
    public String readDocument(File file) throws IOException {
        if (file == null || !file.exists() || !file.isFile()) {
            throw new IOException("File not found: " + (file == null ? "null" : file.getName()));
        }
        if (!file.getName().toLowerCase().endsWith(".txt")) {
            throw new IOException("Not a TXT file: " + file.getName());
        }

        StringBuilder content = new StringBuilder();

        // try-with-resources: the reader is closed automatically, even on error
        try (BufferedReader reader =
                     new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }

        // Remove the invisible BOM character some editors add at the start of a file
        String text = content.toString().replace("\uFEFF", "");

        if (text.trim().isEmpty()) {
            throw new IOException("Document is empty: " + file.getName());
        }
        return text;
    }
}