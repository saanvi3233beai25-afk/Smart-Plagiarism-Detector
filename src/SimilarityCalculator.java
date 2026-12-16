import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Calculates Cosine Similarity between two word-frequency vectors.
 *
 * Idea: every document is a vector where each word is one dimension and the
 * word count is the value. Cosine similarity measures the angle between two
 * vectors:  similarity = (A . B) / (|A| x |B|)
 * Result: 0 = no shared words, 1 = same word distribution (100%).
 */
public class SimilarityCalculator {

    /** Dot product: for each word in A, multiply its count by the count in B and add up. */
    public long calculateDotProduct(WordFrequency a, WordFrequency b) {
        long dot = 0;
        for (Map.Entry<String, Integer> entry : a.getFrequencyMap().entrySet()) {
            dot += (long) entry.getValue() * b.getFrequency(entry.getKey());
        }
        return dot;
    }

    /** Sum of the squares of all counts (the number under the square root). */
    public long calculateSumOfSquares(WordFrequency a) {
        long sum = 0;
        for (int count : a.getFrequencyMap().values()) {
            sum += (long) count * count;
        }
        return sum;
    }

    /** Length of the vector: square root of the sum of squared counts. */
    public double calculateMagnitude(WordFrequency a) {
        return Math.sqrt(calculateSumOfSquares(a));
    }

    /** Cosine similarity as a value between 0.0 and 1.0. */
    public double calculateCosineSimilarity(WordFrequency a, WordFrequency b) {
        double magnitudeA = calculateMagnitude(a);
        double magnitudeB = calculateMagnitude(b);
        // An empty document has no vector length; avoid dividing by zero
        if (magnitudeA == 0 || magnitudeB == 0) {
            return 0.0;
        }
        return calculateDotProduct(a, b) / (magnitudeA * magnitudeB);
    }

    /** Converts 0.0-1.0 into a percentage rounded to 2 decimal places. */
    public double toPercentage(double cosine) {
        return Math.round(cosine * 10000.0) / 100.0;
    }

    /** Step-by-step explanation of the calculation, shown in the results screen and report. */
    public String explain(WordFrequency a, WordFrequency b) {
        List<String> shared = a.getCommonWords(b);
        long dot = calculateDotProduct(a, b);
        long squaresA = calculateSumOfSquares(a);
        long squaresB = calculateSumOfSquares(b);
        double cosine = calculateCosineSimilarity(a, b);

        StringBuilder text = new StringBuilder();
        text.append("Cosine similarity compares two word-frequency vectors.\n");
        text.append("Formula: similarity = (A . B) / (|A| x |B|)\n\n");

        text.append("Step 1 - Dot product (A . B): multiply the counts of each shared word and add them.\n");
        if (shared.isEmpty()) {
            text.append("   No shared words, so A . B = 0\n");
        } else {
            // Show at most 8 terms so the line stays readable
            StringBuilder termsText = new StringBuilder();
            for (int i = 0; i < shared.size() && i < 8; i++) {
                String word = shared.get(i);
                if (i > 0) {
                    termsText.append(" + ");
                }
                termsText.append(word).append("(").append(a.getFrequency(word))
                        .append("x").append(b.getFrequency(word)).append(")");
            }
            String terms = termsText.toString();
            String more = shared.size() > 8 ? " + ..." : "";
            text.append("   ").append(terms).append(more).append(" = ").append(dot).append("\n");
            text.append("   (").append(shared.size()).append(" shared words)\n");
        }

        text.append(String.format(Locale.US,
                "Step 2 - Length of A: |A| = sqrt(%d) = %.4f%n", squaresA, calculateMagnitude(a)));
        text.append(String.format(Locale.US,
                "Step 3 - Length of B: |B| = sqrt(%d) = %.4f%n", squaresB, calculateMagnitude(b)));
        text.append(String.format(Locale.US,
                "Step 4 - Similarity = %d / (%.4f x %.4f) = %.4f = %.2f%%%n",
                dot, calculateMagnitude(a), calculateMagnitude(b), cosine, toPercentage(cosine)));
        return text.toString();
    }
}