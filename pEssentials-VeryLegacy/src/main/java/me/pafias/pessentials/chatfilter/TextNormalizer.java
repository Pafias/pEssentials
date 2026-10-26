package me.pafias.pessentials.chatfilter;

import java.text.Normalizer;
import java.util.Collections;
import java.util.HashMap;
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

    private static final Map<Character, Character> CHAR_MAP = new HashMap<>();

    // The first replacement is the usual reading, the rest are other letters people use it for.
    // Symbols standing in for a vowel can stand in for any vowel, so "n4gger" is caught too
    private static final Map<Character, char[]> AMBIGUOUS_CHAR_MAP = new HashMap<>();

    static {
        CHAR_MAP.put('5', 's');
        CHAR_MAP.put('$', 's');

        CHAR_MAP.put('7', 't');
        CHAR_MAP.put('+', 't');

        CHAR_MAP.put('8', 'b');

        CHAR_MAP.put('6', 'g');
        CHAR_MAP.put('9', 'g');

        CHAR_MAP.put('ı', 'i');

        // Cyrillic homoglyphs
        CHAR_MAP.put('а', 'a');
        CHAR_MAP.put('е', 'e');
        CHAR_MAP.put('ё', 'e');
        CHAR_MAP.put('о', 'o');
        CHAR_MAP.put('р', 'p');
        CHAR_MAP.put('с', 'c');
        CHAR_MAP.put('х', 'x');
        CHAR_MAP.put('у', 'y');
        CHAR_MAP.put('к', 'k');
        CHAR_MAP.put('м', 'm');
        CHAR_MAP.put('т', 't');
        CHAR_MAP.put('н', 'h');
        CHAR_MAP.put('в', 'b');
        CHAR_MAP.put('і', 'i');
        CHAR_MAP.put('ј', 'j');
        CHAR_MAP.put('ѕ', 's');
        CHAR_MAP.put('ԁ', 'd');
        CHAR_MAP.put('ԛ', 'q');

        // Greek homoglyphs
        CHAR_MAP.put('α', 'a');
        CHAR_MAP.put('β', 'b');
        CHAR_MAP.put('ε', 'e');
        CHAR_MAP.put('ι', 'i');
        CHAR_MAP.put('κ', 'k');
        CHAR_MAP.put('ο', 'o');
        CHAR_MAP.put('ρ', 'p');
        CHAR_MAP.put('τ', 't');
        CHAR_MAP.put('υ', 'y');
        CHAR_MAP.put('χ', 'x');
        CHAR_MAP.put('ν', 'v');

        AMBIGUOUS_CHAR_MAP.put('1', new char[]{'i', 'l', 't'});
        AMBIGUOUS_CHAR_MAP.put('!', new char[]{'i', 'l'});
        AMBIGUOUS_CHAR_MAP.put('|', new char[]{'i', 'l'});
        AMBIGUOUS_CHAR_MAP.put('4', new char[]{'a', 'i', 'e', 'o', 'u'});
        AMBIGUOUS_CHAR_MAP.put('@', new char[]{'a', 'i', 'e', 'o', 'u'});
        AMBIGUOUS_CHAR_MAP.put('3', new char[]{'e', 'i', 'a', 'o', 'u'});
        AMBIGUOUS_CHAR_MAP.put('0', new char[]{'o', 'i', 'a', 'e', 'u'});
        AMBIGUOUS_CHAR_MAP.put('*', new char[]{'i', 'a', 'e', 'o', 'u'});
    }

    private TextNormalizer() {
    }

    static String normalize(String input) {
        // Never empty, there is always at least the usual reading
        return normalizeVariants(input).iterator().next();
    }

    static Set<String> normalizeVariants(String input) {
        if (input == null || input.trim().isEmpty()) {
            return Collections.singleton("");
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
