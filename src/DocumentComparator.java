import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Coordinates the whole analysis:
 * read files -> clean text -> count words -> compare every pair of documents.
 */
public class DocumentComparator {

    private final DocumentReader reader = new DocumentReader();
    private final TextPreprocessor preprocessor = new TextPreprocessor();
    private final PhraseMatcher phraseMatcher = new PhraseMatcher();
    private final SimilarityCalculator calculator = new SimilarityCalculator();
    private final ComparisonPipeline pipeline = new ComparisonPipeline();

    /**
     * Reads and cleans every file.
     * @throws IOException if a file is invalid, empty, or has no meaningful words left
     */
    public List<Document> loadDocuments(List<File> files) throws IOException {
        List<Document> documents = new ArrayList<Document>();
        for (File file : files) {
            documents.add(toDocument(file.getName(), reader.readDocument(file)));
        }
        return documents;
    }

    /** Cleans raw text and wraps it in a Document. Shared by file and pasted-text comparison. */
    private Document toDocument(String name, String rawText) throws IOException {
        List<String> words = preprocessor.preprocess(rawText);
        if (words.isEmpty()) {
            throw new IOException("No meaningful words found in: " + name
                    + " (it only contains stop words or symbols)");
        }
        return new Document(name, words);
    }

    /**
     * Compares two pieces of text typed or pasted by the user (no files involved).
     * Returns a list with one result so it can flow through the same results screen as files.
     * @throws IOException if a text is empty or has no meaningful words left
     */
    public List<ComparisonResult> compareTexts(String nameA, String textA,
                                               String nameB, String textB) throws IOException {
        if (textA == null || textA.trim().isEmpty()) {
            throw new IOException(nameA + " is empty.");
        }
        if (textB == null || textB.trim().isEmpty()) {
            throw new IOException(nameB + " is empty.");
        }
        Document a = toDocument(nameA, textA);
        Document b = toDocument(nameB, textB);
        List<ComparisonResult> results = new ArrayList<ComparisonResult>();
        results.add(comparePair(a, b));
        return results;
    }

    /**
     * Compares EVERY document with EVERY other document (each pair once).
     * n documents give n*(n-1)/2 pairs. Results are sorted, highest similarity first.
     */
    public List<ComparisonResult> compareAll(List<File> files) throws IOException {
        if (files == null || files.size() < 2) {
            throw new IllegalArgumentException("Please select at least two documents.");
        }
        return comparePairs(loadDocuments(files));
    }

    /**
     * Same as compareAll, but the text of every document is already available. Used by the web server.
     * @throws IOException if a document is empty or has no meaningful words
     */
    public List<ComparisonResult> compareNamedTexts(List<String> names, List<String> texts) throws IOException {
        if (names == null || texts == null || names.size() < 2 || names.size() != texts.size()) {
            throw new IllegalArgumentException("Please provide at least two documents.");
        }
        List<Document> documents = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            // Remove the invisible BOM character some editors add at the start of a file
            String text = texts.get(i).replace("\uFEFF", "");
            if (text.trim().isEmpty()) {
                throw new IOException("Document is empty: " + names.get(i));
            }
            documents.add(toDocument(names.get(i), text));
        }
        return comparePairs(documents);
    }

    /** Builds every pair once, compares the pairs on worker threads, highest similarity first. */
    private List<ComparisonResult> comparePairs(List<Document> documents) {
        List<Pair<Document, Document>> pairs = IntStream.range(0, documents.size())
                .boxed()
                .flatMap(i -> documents.stream().skip(i + 1)
                        .map(other -> new Pair<>(documents.get(i), other)))
                .collect(Collectors.toList());
        List<ComparisonResult> results = pipeline.process(pairs,
                (Pair<Document, Document> p) -> comparePair(p.getFirst(), p.getSecond()));
        return results.stream()
                .sorted(Comparator.comparingDouble(ComparisonResult::getSimilarityPercent).reversed())
                .collect(Collectors.toList());
    }

    public TextPreprocessor getPreprocessor() {
        return preprocessor;
    }

    /** Compares two documents and bundles everything into a ComparisonResult. */
    public ComparisonResult comparePair(Document a, Document b) {
        WordFrequency freqA = a.getFrequency();
        WordFrequency freqB = b.getFrequency();

        double cosine = calculator.calculateCosineSimilarity(freqA, freqB);
        double percent = calculator.toPercentage(cosine);

        return new ComparisonResult(
                a.getName(),
                b.getName(),
                percent,
                freqA.getCommonWords(freqB),
                phraseMatcher.findMatchingPhrases(a.getWords(), b.getWords()),
                freqA.getUniqueWords(freqB),
                freqB.getUniqueWords(freqA),
                calculator.explain(freqA, freqB));
    }
}