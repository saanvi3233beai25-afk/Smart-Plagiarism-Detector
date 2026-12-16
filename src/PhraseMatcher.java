import java.util.TreeSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Finds matching phrases of 2 or 3 consecutive words between two documents.
 * A phrase is much stronger evidence of copying than a single shared word,
 * because many different texts share words like "data" or "people".
 */
public class PhraseMatcher {

    public static final int MIN_PHRASE_LENGTH = 2;
    public static final int MAX_PHRASE_LENGTH = 3;

    /**
     * Slides a window of n words over the list.
     * [a, b, c, d] with n = 2  ->  ["a b", "b c", "c d"]
     */
    public List<String> buildPhrases(List<String> words, int n) {
        List<String> phrases = new ArrayList<String>();
        for (int i = 0; i + n <= words.size(); i++) {
            phrases.add(String.join(" ", words.subList(i, i + n)));
        }
        return phrases;
    }

    /** Phrases of exactly n words that appear in both documents. */
    public List<String> findCommonPhrases(List<String> wordsA, List<String> wordsB, int n) {
        // HashSet = fast lookup, and it removes duplicates automatically
        Set<String> phrasesOfB = new HashSet<String>(buildPhrases(wordsB, n));
        // TreeSet removes duplicates and keeps the phrases sorted (A to Z)
        Set<String> common = new TreeSet<String>();
        for (String phrase : buildPhrases(wordsA, n)) {
            if (phrasesOfB.contains(phrase)) {
                common.add(phrase);
            }
        }
        return new ArrayList<String>(common);
    }

    /**
     * All matching phrases (3-word first, then 2-word).
     * A 2-word phrase is skipped when it is already part of a matching
     * 3-word phrase, so "machine learning algorithms" is not listed again
     * as "machine learning" and "learning algorithms".
     */
    public List<String> findMatchingPhrases(List<String> wordsA, List<String> wordsB) {
        List<String> threeWord = findCommonPhrases(wordsA, wordsB, MAX_PHRASE_LENGTH);
        List<String> twoWord = findCommonPhrases(wordsA, wordsB, MIN_PHRASE_LENGTH);

        Stream<String> shortOnes = twoWord.stream()
                .filter(phrase -> threeWord.stream()
                        .noneMatch(longer -> (" " + longer + " ").contains(" " + phrase + " ")));
        return Stream.concat(threeWord.stream(), shortOnes).collect(Collectors.toList());
    }
}
