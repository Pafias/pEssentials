package me.pafias.pessentials.chatfilter;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * @param tokens variants of each word on its own, plus runs of tiny fragments like "n i g g a"
 * @param joined variants of neighbouring words glued together, only ever matched as a whole
 */
record FilterCandidates(
        Set<String> tokens,
        Set<String> joined
) {

    // How many neighbouring words get glued together to catch "n4 gger" style splits
    private static final int MAX_JOINED_TOKENS = 3;

    static FilterCandidates of(String input, Set<String> allowedWords) {
        if (input == null || input.isBlank()) {
            return new FilterCandidates(Set.of(), Set.of());
        }

        final String[] tokens = input
                .toLowerCase(Locale.ROOT)
                .trim()
                .split("\\s+");

        final Set<String> candidates = new LinkedHashSet<>();

        for (final String token : tokens) {
            if (!isAllowed(token, allowedWords)) {
                addNonBlankVariants(candidates, token);
            }
        }

        final StringBuilder fragmentedRun = new StringBuilder();
        int fragmentedTokenCount = 0;

        for (final String token : tokens) {
            final String cleanedToken = TextNormalizer.normalize(token);

            if (!cleanedToken.isBlank() && cleanedToken.length() <= 2) {
                fragmentedRun.append(token);
                fragmentedTokenCount++;
                continue;
            }

            addFragmentedCandidate(
                    candidates,
                    fragmentedRun,
                    fragmentedTokenCount
            );

            fragmentedRun.setLength(0);
            fragmentedTokenCount = 0;
        }

        addFragmentedCandidate(
                candidates,
                fragmentedRun,
                fragmentedTokenCount
        );

        candidates.remove("");

        final Set<String> joined = new LinkedHashSet<>();

        for (int start = 0; start < tokens.length; start++) {
            final StringBuilder glued = new StringBuilder(tokens[start]);

            for (int end = start + 1; end < tokens.length && end < start + MAX_JOINED_TOKENS; end++) {
                glued.append(tokens[end]);
                addNonBlankVariants(joined, glued.toString());
            }
        }

        return new FilterCandidates(candidates, joined);
    }

    // Plurals of allowed words are fine too ("nigerians")
    private static boolean isAllowed(String token, Set<String> allowedWords) {
        final String letters = TextNormalizer.letters(token);
        return allowedWords.contains(letters)
                || letters.endsWith("s") && allowedWords.contains(letters.substring(0, letters.length() - 1))
                || letters.endsWith("es") && allowedWords.contains(letters.substring(0, letters.length() - 2));
    }

    private static void addNonBlankVariants(
            Set<String> candidates,
            String input
    ) {
        for (final String variant : TextNormalizer.normalizeVariants(input)) {
            if (!variant.isBlank()) {
                candidates.add(variant);
            }
        }
    }

    private static void addFragmentedCandidate(
            Set<String> candidates,
            StringBuilder fragmentedRun,
            int tokenCount
    ) {
        if (tokenCount < 2) {
            return;
        }

        addNonBlankVariants(candidates, fragmentedRun.toString());
    }
}
