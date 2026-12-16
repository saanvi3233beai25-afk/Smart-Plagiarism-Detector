import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Application entry point - console (text) version.
 * All input and output happens in this window. No browser, no web server.
 */
public class Main {

    private static final Scanner in = new Scanner(System.in);
    private static final DocumentComparator comparator = new DocumentComparator();
    private static final HistoryStore store = Stores.open();
    private static final CsvFiles csv = new CsvFiles();

    public static void main(String[] args) {
        loadStopWords(comparator);
        System.out.println("==============================================");
        System.out.println("   Smart Plagiarism Detection System");
        System.out.println("==============================================");

        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("1. Compare TXT files (2 or more)");
            System.out.println("2. Compare two typed/pasted texts");
            System.out.println("3. View report history");
            System.out.println("4. Delete from history");
            System.out.println("5. Add note to a history record");
            System.out.println("6. Statistics report");
            System.out.println("7. Export history to CSV");
            System.out.println("8. Import history from CSV");
            System.out.println("9. Exit");
            String choice = ask("Choose an option (1-9): ");

            switch (choice) {
                case "1": compareFiles(); break;
                case "2": compareTyped(); break;
                case "3": showHistory(); break;
                case "4": deleteHistory(); break;
                case "5": addNote(); break;
                case "6": System.out.println(Statistics.report(store.findAll())); break;
                case "7": exportCsv(); break;
                case "8": importCsv(); break;
                case "9": running = false; break;
                default: System.out.println("Invalid choice. Please enter a number from 1 to 9.");
            }
        }
        System.out.println("Goodbye!");
    }

    // ------------------------------------------------------------ actions

    /** Option 1: the user types file paths; every file is compared with every other. */
    private static void compareFiles() {
        System.out.println("Enter the paths of the TXT files separated by commas.");
        System.out.println("Example: samples/doc1.txt, samples/doc2.txt, samples/doc3.txt");
        String line = ask("Files: ");

        List<File> files = new ArrayList<File>();
        for (String part : line.split(",")) {
            String path = part.trim();
            if (path.length() > 1 && path.startsWith("\"") && path.endsWith("\"")) {
                path = path.substring(1, path.length() - 1);   // allow "quoted paths"
            }
            if (!path.isEmpty()) {
                files.add(new File(path));
            }
        }
        try {
            showResults(comparator.compareAll(files));
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /** Option 2: the user types two texts directly in the console. */
    private static void compareTyped() {
        String textA = readText("Text A");
        String textB = readText("Text B");
        try {
            showResults(comparator.compareTexts("Text A", textA, "Text B", textB));
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /** Option 3: prints the saved comparisons, newest first. */
    private static void showHistory() {
        List<Comparison> saved = store.findAll();
        if (saved.isEmpty()) {
            System.out.println("History is empty.");
            return;
        }
        System.out.println();
        System.out.printf("%-4s %-19s %-30s %8s  %-9s%n", "ID", "Date", "Documents", "Match", "Level");
        System.out.println("-------------------------------------------------------------------------------");
        for (Comparison c : saved) {
            System.out.printf("%-4d %-19s %-30s %7.1f%%  %-9s%n",
                    c.getId(), c.getCreatedAt(),
                    shorten(c.getDocumentA() + " vs " + c.getDocumentB(), 30),
                    c.getSimilarityPercent(), c.getLevel());
        }
        System.out.println("Total: " + saved.size() + " | Highest similarity: "
                + String.format("%.1f%%", store.highestSimilarity()));
    }

    /** Option 4: delete chosen rows or the whole history. */
    private static void deleteHistory() {
        if (store.count() == 0) {
            System.out.println("History is empty.");
            return;
        }
        showHistory();
        String line = ask("Enter IDs to delete (e.g. 1,3), 'all' to clear everything, or press Enter to cancel: ");
        if (line.isEmpty()) {
            return;
        }
        if (line.equalsIgnoreCase("all")) {
            System.out.println(store.deleteAll() + " record(s) deleted.");
            return;
        }
        List<Integer> ids = new ArrayList<Integer>();
        for (String part : line.split(",")) {
            try {
                ids.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException e) {
                System.out.println("Ignored (not a number): " + part.trim());
            }
        }
        System.out.println(store.deleteByIds(ids) + " record(s) deleted.");
    }

    static void loadStopWords(DocumentComparator target) {
        File file = new File("samples/stopwords.txt");
        if (file.exists()) {
            try {
                target.getPreprocessor().loadStopWords(file);
            } catch (IOException e) {
                System.out.println("Could not load stop words: " + e.getMessage());
            }
        }
    }

    private static void addNote() {
        showHistory();
        try {
            int id = Integer.parseInt(ask("ID: "));
            System.out.println(store.updateNote(id, ask("Note: ")) ? "Note saved." : "No record with that ID.");
        } catch (NumberFormatException e) {
            System.out.println("Error: ID must be a number.");
        }
    }

    private static void exportCsv() {
        File file = new File("data/export.csv");
        try {
            csv.write(store.findAll(), file);
            System.out.println("Saved " + file.getPath());
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void importCsv() {
        try {
            List<Comparison> rows = csv.read(new File(ask("CSV file path: ")));
            store.addAll(rows);
            System.out.println(rows.size() + " record(s) imported.");
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------ output

    /** Prints every result in detail, saves them to history. */
    private static void showResults(List<ComparisonResult> results) {
        store.saveAll(results);
        for (ComparisonResult r : results) {
            System.out.println();
            System.out.println("==============================================");
            System.out.println(r.getPairName());
            System.out.println("==============================================");
            System.out.printf("Similarity : %.1f%%  (%s)%n", r.getSimilarityPercent(), r.getSimilarityLevel());
            System.out.println("Why        : " + r.getExplanation());
            System.out.println("Common words (" + r.getCommonWords().size() + "): " + join(r.getCommonWords()));
            System.out.println("Matching phrases (" + r.getMatchingPhrases().size() + "): " + join(r.getMatchingPhrases()));
            System.out.println("Only in " + r.getDocumentA() + ": " + join(r.getUniqueWordsA()));
            System.out.println("Only in " + r.getDocumentB() + ": " + join(r.getUniqueWordsB()));
        }
        System.out.println();
        System.out.println(results.size() + " comparison(s) saved to history.");
    }

    // ------------------------------------------------------------ helpers

    /** Reads a multi-line text. The user finishes by typing END on its own line. */
    private static String readText(String label) {
        System.out.println("Type or paste " + label + ". When finished, type END on a new line:");
        StringBuilder text = new StringBuilder();
        while (in.hasNextLine()) {
            String line = in.nextLine();
            if (line.trim().equalsIgnoreCase("END")) {
                break;
            }
            text.append(line).append("\n");
        }
        return text.toString();
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "9";   // end of input = exit
    }

    private static String join(List<String> items) {
        return items.isEmpty() ? "(none)" : String.join(", ", items);
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }
}
