package me.pafias.pessentials.chatfilter;

public final class BlacklistedWord {

    // One stray letter is only tolerated in longer words, short ones would hit too many real words
    private static final int MIN_STRAY_LETTER_WORD_LENGTH = 5;
    // Shorter words only count at the start or end of a word, as they hide inside too many real ones ("minigame")
    private static final int MIN_ANYWHERE_WORD_LENGTH = 5;

    private final String original;
    private final String normalized;
    private final MatchMode matchMode;

    public BlacklistedWord(String original, String normalized, MatchMode matchMode) {
        this.original = original;
        this.normalized = normalized;
        this.matchMode = matchMode;
    }

    public String original() {
        return original;
    }

    public String normalized() {
        return normalized;
    }

    public MatchMode matchMode() {
        return matchMode;
    }

    boolean matches(FilterCandidates candidates) {
        final int strayLetters = matchMode == MatchMode.CONTAINS && normalized.length() >= MIN_STRAY_LETTER_WORD_LENGTH ? 1 : 0;

        for (final String token : candidates.tokens()) {
            final boolean matches = matchMode == MatchMode.EXACT
                    ? LookalikeMatcher.matchesWhole(token, normalized, 0)
                    : normalized.length() >= MIN_ANYWHERE_WORD_LENGTH
                    ? LookalikeMatcher.contains(token, normalized, strayLetters)
                    : LookalikeMatcher.containsAtEdge(token, normalized, strayLetters);
            if (matches) {
                return true;
            }
        }

        // Glued neighbours only count when they make up the whole word (plus an optional plural),
        // otherwise "are tardy" would match "retard"
        for (final String joined : candidates.joined()) {
            if (LookalikeMatcher.matchesWhole(joined, normalized, strayLetters)) {
                return true;
            }
            if (matchMode == MatchMode.CONTAINS
                    && (joined.endsWith("s") || joined.endsWith("z"))
                    && LookalikeMatcher.matchesWhole(joined.substring(0, joined.length() - 1), normalized, strayLetters)) {
                return true;
            }
        }

        return false;
    }
}
