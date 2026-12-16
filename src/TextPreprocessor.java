import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StreamTokenizer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cleans raw text so documents can be compared fairly.
 * Steps: lowercase -> remove punctuation -> split into words -> remove stop words.
 */
public class TextPreprocessor {

    // HashSet gives very fast "contains" checks for stop words
    private final Set<String> stopWords;

    public TextPreprocessor() {
        String[] words = {
            "a", "an", "and", "are", "as", "at", "be", "been", "but", "by",
            "can", "could", "did", "do", "does", "for", "from", "had", "has",
            "have", "he", "her", "his", "i", "if", "in", "into", "is", "it",
            "its", "me", "my", "no", "not", "of", "on", "or", "our", "she",
            "so", "than", "that", "the", "their", "them", "then", "there",
            "these", "they", "this", "to", "was", "we", "were", "what", "when",
            "which", "who", "will", "with", "would", "you", "your"
        };
        stopWords = new HashSet<String>(Arrays.asList(words));
    }

    /** Lowercases the text, removes punctuation and collapses extra spaces. */
    public String normalize(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        // Delete apostrophes so "don't" becomes "dont" instead of "don" + "t"
        lower = lower.replace("'", "").replace("\u2019", "");
        // Replace anything that is not a letter, digit or space with a space
        lower = lower.replaceAll("[^\\p{L}\\p{N}\\s]", " ");
        // Collapse tabs, new lines and repeated spaces into one space
        return lower.replaceAll("\\s+", " ").trim();
    }

    /** Full pipeline: returns the cleaned words with stop words removed. */
    public List<String> preprocess(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return new ArrayList<String>();
        }
        return Arrays.stream(normalized.split(" "))
               .filter(word -> !word.isEmpty())
                .collect(Collectors.toList());
    }

    /** Adds extra stop words from a text file, read token by token with StreamTokenizer. */
    public void loadStopWords(File file) throws IOException {
        try (Reader reader = new FileReader(file, StandardCharsets.UTF_8)) {
            StreamTokenizer tokens = new StreamTokenizer(reader);
            tokens.resetSyntax();
            tokens.wordChars(33, Character.MAX_VALUE);
            tokens.whitespaceChars(0, ' ');
            while (tokens.nextToken() != StreamTokenizer.TT_EOF) {
                if (tokens.ttype == StreamTokenizer.TT_WORD) {
                    stopWords.addAll(Arrays.asList(normalize(tokens.sval).split(" ")));
                }
            }
        }
    }

    public Set<String> getStopWords() {
        return Collections.unmodifiableSet(stopWords);
    }

    public boolean isStopWord(String word) {
        return stopWords.contains(word);
    }

    public int getStopWordCount() {
        return stopWords.size();
    }
}