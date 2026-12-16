import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Stream-based reporting on the history. */
public class Statistics {

    public static Map<String, Long> countByLevel(List<Comparison> rows) {
        return rows.stream().collect(Collectors.groupingBy(Comparison::getLevel, TreeMap::new, Collectors.counting()));
    }

    public static double average(List<Comparison> rows) {
        return rows.stream().mapToDouble(Comparison::getSimilarityPercent).average().orElse(0);
    }

    public static double highest(List<Comparison> rows) {
        return rows.stream().mapToDouble(Comparison::getSimilarityPercent).max().orElse(0);
    }

    public static List<String> documents(List<Comparison> rows) {
        return rows.stream()
                .flatMap(c -> Stream.of(c.getDocumentA(), c.getDocumentB()))
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    public static String report(List<Comparison> rows) {
        return String.format("Comparisons: %d%nAverage: %.1f%%%nHighest: %.1f%%%nBy level: %s%nDocuments: %s",
                rows.size(), average(rows), highest(rows), countByLevel(rows), documents(rows));
    }
}
