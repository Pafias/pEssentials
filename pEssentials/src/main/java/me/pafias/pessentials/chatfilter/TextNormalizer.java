package me.pafias.pessentials.chatfilter;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class TextNormalizer {

    private static final int MAX_VARIANTS = 64;

    // Compiled once, as these run for every word of every chat message
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}");
    private static final Pattern NON_LETTERS = Pattern.compile("[^a-z]");

    private static final Map<Character, Character> CHAR_MAP = Map.ofEntries(
            Map.entry('5', 's'),
            Map.entry('$', 's'),

            Map.entry('7', 't'),
            Map.entry('+', 't'),

            Map.entry('8', 'b'),

            Map.entry('6', 'g'),
            Map.entry('9', 'g'),

            Map.entry('ı', 'i'),

            // Cyrillic homoglyphs
            Map.entry('а', 'a'),
            Map.entry('е', 'e'),
            Map.entry('ё', 'e'),
            Map.entry('о', 'o'),
            Map.entry('р', 'p'),
            Map.entry('с', 'c'),
            Map.entry('х', 'x'),
            Map.entry('у', 'y'),
            Map.entry('к', 'k'),
            Map.entry('м', 'm'),
            Map.entry('т', 't'),
            Map.entry('н', 'h'),
            Map.entry('в', 'b'),
            Map.entry('і', 'i'),
            Map.entry('ј', 'j'),
            Map.entry('ѕ', 's'),
            Map.entry('ԁ', 'd'),
            Map.entry('ԛ', 'q'),

            // Greek homoglyphs
            Map.entry('α', 'a'),
            Map.entry('β', 'b'),
            Map.entry('ε', 'e'),
            Map.entry('ι', 'i'),
            Map.entry('κ', 'k'),
            Map.entry('ο', 'o'),
            Map.entry('ρ', 'p'),
            Map.entry('τ', 't'),
            Map.entry('υ', 'y'),
            Map.entry('χ', 'x'),
            Map.entry('ν', 'v')
    );

    // The first replacement is the usual reading, the rest are other letters people use it for.
    // Symbols standing in for a vowel can stand in for any vowel, so "n4gger" is caught too
    private static final Map<Character, char[]> AMBIGUOUS_CHAR_MAP = Map.of(
            '1', new char[]{'i', 'l', 't'},
            '!', new char[]{'i', 'l'},
            '|', new char[]{'i', 'l'},
            '4', new char[]{'a', 'i', 'e', 'o', 'u'},
            '@', new char[]{'a', 'i', 'e', 'o', 'u'},
            '3', new char[]{'e', 'i', 'a', 'o', 'u'},
            '0', new char[]{'o', 'i', 'a', 'e', 'u'},
            '*', new char[]{'i', 'a', 'e', 'o', 'u'}
    );

    private TextNormalizer() {
    }

    static String normalize(String input) {
        return normalizeVariants(input)
                .stream()
                .findFirst()
                .orElse("");
    }

    static Set<String> normalizeVariants(String input) {
        if (input == null || input.isBlank()) {
            return Set.of("");
        }

        String text = input.toLowerCase(Locale.ROOT);

        // NFKD also folds fullwidth, circled and styled letters (ｎ, ⓝ, 𝐧) into plain ones
        text = COMBINING_MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFKD)).replaceAll("");

        Set<String> variants = new LinkedHashSet<>();
        variants.add("");

        for (final char current : text.toCharArray()) {
            final char[] replacements = getReplacements(current);

            if (replacements.length == 0) {
                continue;
            }

            final Set<String> nextVariants = new LinkedHashSet<>();

            for (final String variant : variants) {
                for (final char replacement : replacements) {
                    nextVariants.add(variant + replacement);

                    if (nextVariants.size() >= MAX_VARIANTS) {
                        break;
                    }
                }

                if (nextVariants.size() >= MAX_VARIANTS) {
                    break;
                }
            }

            variants = nextVariants;
        }

        final Set<String> collapsed = new LinkedHashSet<>();

        for (final String variant : variants) {
            collapsed.add(collapseRepeatedCharacters(variant));
        }

        return collapsed;
    }

    /**
     * The plain letters of a word, without any leetspeak or repeat collapsing, used for the allowlist.
     * Collapsing would turn the slur into the allowed "niger", so the allowlist has to compare the raw spelling.
     */
    static String letters(String input) {
        return NON_LETTERS.matcher(Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFKD)).replaceAll("");
    }

    private static char[] getReplacements(char current) {
        final char[] ambiguous = AMBIGUOUS_CHAR_MAP.get(current);

        if (ambiguous != null) {
            return ambiguous;
        }

        final Character replacement = CHAR_MAP.get(current);

        if (replacement != null) {
            return new char[]{replacement};
        }

        if (current >= 'a' && current <= 'z') {
            return new char[]{current};
        }

        if (current >= '0' && current <= '9') {
            return new char[]{current};
        }

        return new char[0];
    }

    private static String collapseRepeatedCharacters(String input) {
        final StringBuilder builder = new StringBuilder(input.length());

        char previous = 0;

        for (final char current : input.toCharArray()) {
            if (current != previous) {
                builder.append(current);
                previous = current;
            }
        }

        return builder.toString();
    }
}
