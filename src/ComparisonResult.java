import java.util.List;

/**
 * Result of comparing ONE pair of documents (kept in memory, shown on screen). The saved history record is a different class: Comparison.
 */
public class ComparisonResult {

    private final String documentA;
    private final String documentB;
    private final double similarityPercent;
    private final List<String> commonWords;
    private final List<String> matchingPhrases;
    private final List<String> uniqueWordsA;
    private final List<String> uniqueWordsB;
    private final String explanation;

    public ComparisonResult(String documentA, String documentB, double similarityPercent,
                            List<String> commonWords, List<String> matchingPhrases,
                            List<String> uniqueWordsA, List<String> uniqueWordsB,
                            String explanation) {
        this.documentA = documentA;
        this.documentB = documentB;
        this.similarityPercent = similarityPercent;
        this.commonWords = List.copyOf(commonWords);
        this.matchingPhrases = List.copyOf(matchingPhrases);
        this.uniqueWordsA = List.copyOf(uniqueWordsA);
        this.uniqueWordsB = List.copyOf(uniqueWordsB);
        this.explanation = explanation;
    }

    public String getDocumentA() { return documentA; }
    public String getDocumentB() { return documentB; }
    public double getSimilarityPercent() { return similarityPercent; }
    public List<String> getCommonWords() { return commonWords; }
    public List<String> getMatchingPhrases() { return matchingPhrases; }
    public List<String> getUniqueWordsA() { return uniqueWordsA; }
    public List<String> getUniqueWordsB() { return uniqueWordsB; }
    public String getExplanation() { return explanation; }

    /** Simple guideline label. These thresholds are our own rule of thumb, not a legal standard. */
    public String getSimilarityLevel() {
        if (similarityPercent >= 75) return "Very high";
        if (similarityPercent >= 50) return "High";
        if (similarityPercent >= 20) return "Moderate";
        return "Low";
    }

    /** Names of the pair, e.g. "doc1.txt vs doc2.txt". */
    public String getPairName() {
        return documentA + " vs " + documentB;
    }
}