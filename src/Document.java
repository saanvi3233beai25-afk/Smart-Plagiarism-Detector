import java.util.List;

/**
 * One uploaded document after reading and cleaning.
 * Keeps the file name, the cleaned word list and its word frequencies together.
 */
public class Document {

    private final String name;
    private final List<String> words;
    private final WordFrequency frequency;

    public Document(String name, List<String> words) {
        this.name = name;
        this.words = List.copyOf(words);
        this.frequency = new WordFrequency(words);
    }

    public String getName() {
        return name;
    }

    public List<String> getWords() {
        return words;
    }

    public WordFrequency getFrequency() {
        return frequency;
    }
}