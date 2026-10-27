package me.pafias.pessentials.chatfilter;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class LookalikeMatcher {

    // What people type in place of a letter to get past the filter, like the l in "nlgger".
    // This only goes one way: a y in a message can stand in for the i in a blacklisted word, but the blacklisted word
    // itself is never rewritten, so "tranny" doesn't turn into "trani" and match "constraining".
    // Every entry still lets more normal words through to the matcher, so check new ones against a dictionary
    private static final Map<Character, List<String>> LOOKALIKES = new HashMap<>();

    static {
        LOOKALIKES.put('i', Arrays.asList("l", "y", "j"));
        LOOKALIKES.put('g', Collections.singletonList("q"));
        LOOKALIKES.put('m', Collections.singletonList("rn"));
        LOOKALIKES.put('w', Collections.singletonList("vv"));
        LOOKALIKES.put('d', Collections.singletonList("cl"));
        LOOKALIKES.put('u', Collections.singletonList("v"));
        LOOKALIKES.put('v', Collections.singletonList("u"));
        LOOKALIKES.put('s', Collections.singletonList("z"));
        LOOKALIKES.put('f', Collections.singletonList("ph"));
    }

    private static final String[] SLANG_ENDINGS = {"", "s", "z", "h", "hs", "hz"};

    private LookalikeMatcher() {
    }

    static boolean contains(String input, String word, int strayLetters) {
        for (int start = 0; start < input.length(); start++) {
            if (matchFrom(input, start, word, 0, strayLetters, false)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Like {@link #contains}, but only where the word starts or ends the input, the end allowing a slang ending ("niggaz").
     * For short words, which otherwise turn up inside too many real ones, like "niga" in "minigame" and "shenanigan"
     */
    static boolean containsAtEdge(String input, String word, int strayLetters) {
        if (matchFrom(input, 0, word, 0, strayLetters, false)) {
            return true;
        }
        for (final String ending : SLANG_ENDINGS) {
            if (!input.endsWith(ending)) {
                continue;
            }
            final String stem = input.substring(0, input.length() - ending.length());
            for (int start = 1; start < stem.length(); start++) {
                if (matchFrom(stem, start, word, 0, strayLetters, true)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean matchesWhole(String input, String word, int strayLetters) {
        return matchFrom(input, 0, word, 0, strayLetters, true);
    }

    private static List<String> lookalikes(char letter) {
        final List<String> lookalikes = LOOKALIKES.get(letter);
        return lookalikes != null ? lookalikes : Collections.<String>emptyList();
    }

    private static boolean matchFrom(String input, int inputIndex, String word, int wordIndex, int strayLetters, boolean whole) {
        if (wordIndex == word.length()) {
            return !whole || inputIndex == input.length();
        }
        if (inputIndex >= input.length()) {
            return false;
        }

        final char expected = word.charAt(wordIndex);
        if (input.charAt(inputIndex) == expected
                && matchFrom(input, inputIndex + 1, word, wordIndex + 1, strayLetters, whole)) {
            return true;
        }
        for (final String lookalike : lookalikes(expected)) {
            if (input.startsWith(lookalike, inputIndex)
                    && matchFrom(input, inputIndex + lookalike.length(), word, wordIndex + 1, strayLetters, whole)) {
                return true;
            }
        }

        if (wordIndex == 0) {
            return false;
        }

        // Lookalikes and stray letters can leave repeats that collapsing missed ("nlig", "nighger" without the h),
        // those still count as the letter before
        final char previous = word.charAt(wordIndex - 1);
        if (input.charAt(inputIndex) == previous
                && matchFrom(input, inputIndex + 1, word, wordIndex, strayLetters, whole)) {
            return true;
        }
        for (final String lookalike : lookalikes(previous)) {
            if (input.startsWith(lookalike, inputIndex)
                    && matchFrom(input, inputIndex + lookalike.length(), word, wordIndex, strayLetters, whole)) {
                return true;
            }
        }

        // One stray letter wedged inside the word, like the h in "nihgger"
        return strayLetters > 0 && matchFrom(input, inputIndex + 1, word, wordIndex, strayLetters - 1, whole);
    }
}
