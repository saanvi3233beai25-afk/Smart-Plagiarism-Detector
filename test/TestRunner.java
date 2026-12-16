import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Plain Java tests (no JUnit needed). Run from the project folder. */
public class TestRunner {
    private static int passed, failed;

    private static void check(String name, BooleanSupplier test) {
        boolean ok;
        try {
            ok = test.getAsBoolean();
        } catch (RuntimeException e) {
            ok = false;
        }
        if (ok) passed++;
        else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    public static void main(String[] args) throws Exception {
        File temp = Files.createTempDirectory("pd").toFile();
        TextPreprocessor pre = new TextPreprocessor();
        check("stop words removed", () -> pre.preprocess("The cat is on the mat").equals(List.of("cat", "mat")));

        File stop = new File(temp, "stop.txt");
        new ReportWriter().write("Cat dog", stop);
        pre.loadStopWords(stop);
        check("StreamTokenizer loads extra stop words", () -> pre.preprocess("cat dog mat").equals(List.of("mat")));
        File backup = new File(temp, "copy.txt");
        new ReportWriter().copy(stop, backup);
        check("byte stream copy", () -> backup.length() == stop.length());

        DocumentComparator comparator = new DocumentComparator();
        ComparisonResult same = comparator.compareTexts("a", "data science rocks", "b", "data science rocks").get(0);
        check("identical texts give 100%", () -> same.getSimilarityPercent() == 100.0);
        ComparisonResult different = comparator.compareTexts("a", "alpha beta", "b", "gamma delta").get(0);
        check("different texts give 0%", () -> different.getSimilarityPercent() == 0.0);
        check("empty text rejected", () -> {
            try {
                comparator.compareTexts("a", " ", "b", "x");
                return false;
            } catch (IOException e) {
                return true;
            }
        });

        List<Integer> numbers = IntStream.range(0, 500).boxed().collect(Collectors.toList());
        check("wait/notify pipeline keeps order", () -> new ComparisonPipeline()
                .<Integer, Integer>process(numbers, n -> n * 2)
                .equals(numbers.stream().map(n -> n * 2).collect(Collectors.toList())));
        check("pipeline reports worker errors", () -> {
            try {
                new ComparisonPipeline().<Integer, Integer>process(numbers, n -> n / 0);
                return false;
            } catch (ArithmeticException e) {
                return true;
            }
        });

        testStore("memory", new ComparisonStore());
        testStore("CSV file", new CsvComparisonStore(new File(temp, "history.csv")));
        try {
            Database db = new Database("jdbc:sqlite:" + new File(temp, "test.db").getPath());
            testStore("JDBC", new JdbcComparisonStore(db));
            check("JDBC data persists", () -> {
                try {
                    return new JdbcComparisonStore(db).count() > 0;
                } catch (java.sql.SQLException e) {
                    return false;
                }
            });
        } catch (java.sql.SQLException e) {
            System.out.println("SKIP  JDBC tests (" + e.getMessage() + ")");
        }
        check("CSV history reloads from file", () -> {
            try {
                return new CsvComparisonStore(new File(temp, "history.csv")).count() > 0;
            } catch (IOException e) {
                return false;
            }
        });
        check("bad CSV rejected", () -> {
            try {
                new CsvFiles().parseText("wrong,header\n1,2");
                return false;
            } catch (IOException e) {
                return true;
            }
        });

        testWeb();
        System.out.println("\n" + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static Comparison row(String name) {
        return new Comparison(0, name, "b.txt", 42.5, "Moderate", 3, 1, "2026-01-01 10:00:00", "");
    }

    private static void testStore(String label, HistoryStore store) {
        String tricky = "x'); DROP TABLE comparisons; --, \"q\"\n=2+3";
        store.addAll(new ArrayList<>(List.of(row("a.txt"), row(tricky))));
        check(label + ": create and read", () -> store.count() == 2 && store.findAll().get(0).getDocumentA().equals(tricky));
        check(label + ": CSV round trip", () -> {
            try {
                CsvFiles csv = new CsvFiles();
                return csv.parseText(csv.toCsv(store.findAll())).get(0).getDocumentA().equals(tricky);
            } catch (IOException e) {
                return false;
            }
        });
        int id = store.findAll().get(0).getId();
        check(label + ": update note", () -> store.updateNote(id, "checked") && store.findAll().get(0).getNote().equals("checked"));
        check(label + ": delete", () -> store.deleteByIds(List.of(id)) == 1 && store.count() == 1);
    }

    private static void testWeb() throws Exception {
        WebServer server = new WebServer(new ComparisonStore());
        String base = "http://127.0.0.1:" + server.start(0);
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> page = client.send(HttpRequest.newBuilder(URI.create(base + "/")).build(),
                HttpResponse.BodyHandlers.ofString());
        check("web: page served", () -> page.statusCode() == 200 && page.body().contains("app.js"));
        HttpResponse<String> result = post(client, base, "name=a&text=data+science&name=b&text=data+science", null);
        check("web: compare", () -> result.statusCode() == 200 && result.body().contains("\"percent\":100.0"));
        int bad = post(client, base, "name=a&text=only+one", null).statusCode();
        check("web: bad input gives 400", () -> bad == 400);
        int foreign = post(client, base, "", "http://evil.example").statusCode();
        check("web: other origins blocked", () -> foreign == 403);
        server.stop();
    }

    private static HttpResponse<String> post(HttpClient client, String base, String body, String origin) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + "/api/compare"))
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (origin != null) request.header("Origin", origin);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
