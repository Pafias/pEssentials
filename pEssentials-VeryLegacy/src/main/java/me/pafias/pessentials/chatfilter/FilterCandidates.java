package me.pafias.pessentials.chatfilter;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class FilterCandidates {

    interface NameLookup {
        boolean isPlayerName(String name);
    }

    // How many neighbouring words get glued together to catch "n4 gger" style splits
    private static final int MAX_JOINED_TOKENS = 3;
    private static final Pattern EDGE_PUNCTUATION = Pattern.compile("^[^a-z0-9_]+|[^a-z0-9_]+$");
    private static final Pattern VALID_NAME = Pattern.compile("[a-z0-9_]{3,16}");

    private final Set<String> tokens;
    private final Set<String> joined;

    /**
     * @param tokens variants of each word on its own, plus runs of tiny fragments like "n i g g a"
     * @param joined variants of neighbouring words glued together, only ever matched as a whole
     */
    private FilterCandidates(Set<String> tokens, Set<String> joined) {
        this.tokens = tokens;
        this.joined = joined;
    }

    Set<String> tokens() {
        return tokens;
    }

    Set<String> joined() {
        return joined;
    }

    static FilterCandidates of(String input, Set<String> allowedWords, NameLookup nameLookup) {
        if (input == null || input.trim().isEmpty()) {
            return new FilterCandidates(Collections.<String>emptySet(), Collections.<String>emptySet());
        }

        final String[] tokens = input
                .toLowerCase(Locale.ROOT)
                .trim()
                .split("\\s+");

        // Player names are let through as-is, so people can mention someone whose name looks like a blocked word
        final boolean[] names = new boolean[tokens.length];
        for (int i = 0; i < tokens.length; i++)
            names[i] = isPlayerName(tokens[i], nameLookup);

        final Set<String> candidates = new LinkedHashSet<>();

        for (int i = 0; i < tokens.length; i++) {
            if (!names[i] && !isAllowed(tokens[i], allowedWords)) {
                addNonBlankVariants(candidates, tokens[i]);
            }
        }

        final StringBuilder fragmentedRun = new StringBuilder();
        int fragmentedTokenCount = 0;

        for (int i = 0; i < tokens.length; i++) {
            final String token = tokens[i];
            final String cleanedToken = TextNormalizer.normalize(token);

            if (!names[i] && !cleanedToken.trim().isEmpty() && cleanedToken.length() <= 2) {
                fragmentedRun.append(token);
                fragmentedTokenCount++;
                continue;
            }

            addFragmentedCandidate(candidates, fragmentedRun, fragmentedTokenCount);

            fragmentedRun.setLength(0);
            fragmentedTokenCount = 0;
        }

        addFragmentedCandidate(candidates, fragmentedRun, fragmentedTokenCount);

        candidates.remove("");

        final Set<String> joined = new LinkedHashSet<>();

        for (int start = 0; start < tokens.length; start++) {
            if (names[start]) continue;
            final StringBuilder glued = new StringBuilder(tokens[start]);

            for (int end = start + 1; end < tokens.length && end < start + MAX_JOINED_TOKENS && !names[end]; end++) {
                glued.append(tokens[end]);
                addNonBlankVariants(joined, glued.toString());
            }
        }

        return new FilterCandidates(candidates, joined);
    }

    // Ignores surrounding punctuation and a possessive, so "@r4tard3d," and "r4tard3d's" count too
    private static boolean isPlayerName(String token, NameLookup nameLookup) {
        final String trimmed = EDGE_PUNCTUATION.matcher(token).replaceAll("");
        final String name = trimmed.endsWith("'s") || trimmed.endsWith("\u2019s")
                ? trimmed.substring(0, trimmed.length() - 2)
                : trimmed;
        return VALID_NAME.matcher(name).matches() && nameLookup.isPlayerName(name);
    }

    // Plurals of allowed words are fine too ("nigerians")
    private static boolean isAllowed(String token, Set<String> allowedWords) {
        final String letters = TextNormalizer.letters(token);
        return allowedWords.contains(letters)
                || letters.endsWith("s") && allowedWords.contains(letters.substring(0, letters.length() - 1))
                || letters.endsWith("es") && allowedWords.contains(letters.substring(0, letters.length() - 2));
    }

    private static void addNonBlankVariants(Set<String> candidates, String input) {
        for (final String variant : TextNormalizer.normalizeVariants(input)) {
            if (!variant.trim().isEmpty()) {
                candidates.add(variant);
            }
        }
    }

    private static void addFragmentedCandidate(Set<String> candidates, StringBuilder fragmentedRun, int tokenCount) {
        if (tokenCount < 2) {
            return;
        }

        addNonBlankVariants(candidates, fragmentedRun.toString());
    }
}
