import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Holds the word frequencies of ONE document.
 * Example: [data, data, learning] -> {data=2, learning=1}
 */
public class WordFrequency {

    // Encapsulation: the map is private, other classes use the methods below
    private final Map<String, Integer> frequencyMap = new HashMap<String, Integer>();
    private int totalWords;

    /** Builds the frequency map from an already-cleaned word list. */
    public WordFrequency(List<String> words) {
        for (String word : words) {
            // if the word is new put 1, otherwise add 1 to the old count
            frequencyMap.merge(word, 1, Integer::sum);
        }
        totalWords = words.size();
    }

    public int getFrequency(String word) {
        return frequencyMap.getOrDefault(word, 0);
    }

    /** Total number of words (counting repeats). */
    public int getTotalWords() {
        return totalWords;
    }

    /** Number of different words. */
    public int getUniqueWordCount() {
        return frequencyMap.size();
    }

    /** Read-only view of the map (used by the cosine similarity). */
    public Map<String, Integer> getFrequencyMap() {
        return Collections.unmodifiableMap(frequencyMap);
    }

    /** The n most frequent words, highest count first (equal counts: A to Z). */
    public List<Map.Entry<String, Integer>> getTopWords(int n) {
        return frequencyMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(n)
                .collect(Collectors.toList());
    }

    /** Words that appear in BOTH this document and the other one (A to Z). */
    public List<String> getCommonWords(WordFrequency other) {
        return frequencyMap.keySet().stream()
                .filter(other.frequencyMap::containsKey)
                .sorted()
                .collect(Collectors.toList());
    }

    /** Words that appear ONLY in this document (A to Z). */
    public List<String> getUniqueWords(WordFrequency other) {
        return frequencyMap.keySet().stream()
                .filter(word -> !other.frequencyMap.containsKey(word))
                .sorted()
                .collect(Collectors.toList());
    }
}
