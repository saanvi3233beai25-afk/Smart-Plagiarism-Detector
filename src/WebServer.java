
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class WebServer {

    private static final int MAX_BODY = 5 * 1024 * 1024;

    private final DocumentComparator comparator = new DocumentComparator();
    private final CsvFiles csv = new CsvFiles();
    private final HistoryStore store;
    private HttpServer server;

    public WebServer(HistoryStore store) {
        this.store = store;
        Main.loadStopWords(comparator);
    }

    public static void main(String[] args) throws IOException {

        int port = Integer.parseInt(
            System.getenv().getOrDefault("PORT", "8080")
        );

        HistoryStore store = Stores.open();

        new WebServer(store).start(port);

        System.out.println("History: " + store.describe());
        System.out.println("Server running on port: " + port);
    }

    public int start(int port) throws IOException {

        server = HttpServer.create(
            new InetSocketAddress("0.0.0.0", port), 0
        );

        server.createContext("/", this::handle);

        server.setExecutor(Executors.newFixedThreadPool(4));

        server.start();

        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
        ((java.util.concurrent.ExecutorService)
            server.getExecutor()).shutdown();
    }

    private void handle(HttpExchange exchange) throws IOException {

        try {

            String host = exchange.getRequestHeaders().getFirst("Host");
            String origin = exchange.getRequestHeaders().getFirst("Origin");

            if (host == null || host.isBlank()
                    || (origin != null
                    && !origin.equals("https://" + host)
                    && !origin.equals("http://" + host))) {

                error(exchange, 403, "Forbidden");
                return;
            }

            route(
                exchange,
                exchange.getRequestMethod() + " "
                + exchange.getRequestURI().getPath()
            );

        } catch (IOException | IllegalArgumentException e) {

            error(exchange, 400, e.getMessage());

        } catch (RuntimeException e) {

            e.printStackTrace();
            error(exchange, 500, "Server error: " + e.getMessage());

        } finally {
            exchange.close();
        }
    }

    private void route(HttpExchange x, String request) throws IOException {

        switch (request) {

            case "GET /":
                file(x, "index.html", "text/html");
                break;

            case "GET /style.css":
                file(x, "style.css", "text/css");
                break;

            case "GET /app.js":
                file(x, "app.js", "text/javascript");
                break;

            case "GET /api/history":
                json(x, history());
                break;

            case "GET /api/export":

                x.getResponseHeaders().set(
                    "Content-Disposition",
                    "attachment; filename=history.csv"
                );

                send(
                    x,
                    200,
                    "text/csv",
                    csv.toCsv(store.findAll())
                        .getBytes(StandardCharsets.UTF_8)
                );

                break;

            case "POST /api/compare":
                json(x, compare(form(x)));
                break;

            case "POST /api/note": {

                Map<String, List<String>> form = form(x);

                String note = first(form, "note");

                if (note.length() > 300) {
                    throw new IllegalArgumentException(
                        "Note is longer than 300 characters"
                    );
                }

                if (!store.updateNote(
                    Integer.parseInt(first(form, "id")), note
                )) {
                    throw new IllegalArgumentException(
                        "No record with that ID"
                    );
                }

                json(x, history());
                break;
            }

            case "POST /api/delete": {

                String ids = first(form(x), "ids");

                if (ids.equals("all")) {
                    store.deleteAll();
                } else {
                    store.deleteByIds(
                        Arrays.stream(ids.split(","))
                            .map(Integer::parseInt)
                            .collect(Collectors.toList())
                    );
                }

                json(x, history());
                break;
            }

            case "POST /api/import":

                store.addAll(
                    csv.parseText(first(form(x), "csv"))
                );

                json(x, history());
                break;

            default:
                error(x, 404, "Not found");
        }
    }

    private Object compare(Map<String, List<String>> form)
            throws IOException {

        List<ComparisonResult> results =
            comparator.compareNamedTexts(
                form.getOrDefault("name", List.of()),
                form.getOrDefault("text", List.of())
            );

        store.saveAll(results);

        return map(
            "stopWords", comparator.getPreprocessor().getStopWords(),

            "results",
            results.stream().map(r -> map(
                "a", r.getDocumentA(),
                "b", r.getDocumentB(),
                "percent", r.getSimilarityPercent(),
                "level", r.getSimilarityLevel(),
                "common", r.getCommonWords(),
                "phrases", r.getMatchingPhrases(),
                "onlyA", r.getUniqueWordsA(),
                "onlyB", r.getUniqueWordsB(),
                "explanation", r.getExplanation()
            )).collect(Collectors.toList())
        );
    }

    private Object history() {

        List<Comparison> rows = store.findAll();

        return map(
            "storage", store.describe(),
            "average", Statistics.average(rows),
            "highest", Statistics.highest(rows),
            "documents", Statistics.documents(rows).size(),
            "levels", Statistics.countByLevel(rows),

            "rows",
            rows.stream().map(c -> map(
                "id", c.getId(),
                "a", c.getDocumentA(),
                "b", c.getDocumentB(),
                "percent", c.getSimilarityPercent(),
                "level", c.getLevel(),
                "date", c.getCreatedAt(),
                "note", c.getNote()
            )).collect(Collectors.toList())
        );
    }

    private static Map<String, Object> map(Object... pairs) {

        Map<String, Object> map = new LinkedHashMap<>();

        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }

        return map;
    }

    private Map<String, List<String>> form(HttpExchange x)
            throws IOException {

        byte[] body = x.getRequestBody()
            .readNBytes(MAX_BODY + 1);

        if (body.length > MAX_BODY) {
            throw new IllegalArgumentException(
                "Documents are too large (limit 5 MB)"
            );
        }

        Map<String, List<String>> form = new LinkedHashMap<>();

        for (String part :
                new String(body, StandardCharsets.UTF_8).split("&")) {

            String[] kv = part.split("=", 2);

            if (kv.length == 2) {

                form.computeIfAbsent(
                    URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    k -> new ArrayList<>()
                ).add(
                    URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                );
            }
        }

        return form;
    }

    private static String first(
            Map<String, List<String>> form, String key) {

        return form.containsKey(key)
            ? form.get(key).get(0)
            : "";
    }

    private void file(
            HttpExchange x, String name, String type)
            throws IOException {

        try (InputStream in =
                new FileInputStream(new File("web", name))) {

            send(x, 200, type, in.readAllBytes());
        }
    }

    private void json(HttpExchange x, Object value)
            throws IOException {

        send(
            x,
            200,
            "application/json",
            Json.write(value).getBytes(StandardCharsets.UTF_8)
        );
    }

    private void error(
            HttpExchange x, int status, String message)
            throws IOException {

        send(
            x,
            status,
            "application/json",
            Json.write(map("error", message))
                .getBytes(StandardCharsets.UTF_8)
        );
    }

    private void send(
            HttpExchange x,
            int status,
            String type,
            byte[] body) throws IOException {

        x.getResponseHeaders().set(
            "Content-Type",
            type + "; charset=utf-8"
        );

        x.getResponseHeaders().set(
            "X-Content-Type-Options",
            "nosniff"
        );

        x.getResponseHeaders().set(
            "Content-Security-Policy",
            "default-src 'self'"
        );

        x.sendResponseHeaders(status, body.length);

        try (OutputStream out = x.getResponseBody()) {
            out.write(body);
        }
    }
}
