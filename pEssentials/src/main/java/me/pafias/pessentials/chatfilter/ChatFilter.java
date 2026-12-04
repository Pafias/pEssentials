package me.pafias.pessentials.chatfilter;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class ChatFilter {

    private final Logger logger;
    private final List<BlacklistedWord> blacklistedWords;
    private final Set<String> allowedWords;

    /**
     * @param config the {@code chat_filter} config section
     */
    public ChatFilter(ConfigurationSection config, Logger logger) {
        this.logger = logger;
        blacklistedWords = loadBlacklistedWords(config);
        allowedWords = config.getStringList("allowed_words")
                .stream()
                .map(TextNormalizer::letters)
                .filter(word -> !word.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * @return the first blacklisted word found in the message, or null if it's clean
     */
    public BlacklistedWord findBlacklistedWord(String message) {
        final FilterCandidates candidates = FilterCandidates.of(message, allowedWords, name -> Bukkit.getPlayerExact(name) != null);

        for (final BlacklistedWord word : blacklistedWords) {
            if (word.matches(candidates)) {
                return word;
            }
        }

        return null;
    }

    private List<BlacklistedWord> loadBlacklistedWords(
            ConfigurationSection config
    ) {
        final List<?> configuredWords =
                config.getList("blacklisted_words", List.of());

        final List<BlacklistedWord> result = new ArrayList<>();

        for (final Object entry : configuredWords) {
            if (entry instanceof String legacyWord) {
                addBlacklistedWord(
                        result,
                        legacyWord,
                        MatchMode.CONTAINS
                );
                continue;
            }

            if (entry instanceof Map<?, ?> configuredWord) {
                final Object wordValue = configuredWord.get("word");

                if (!(wordValue instanceof String word)) {
                    logger.warning(
                            "Ignoring chat-filter entry without a valid word: "
                                    + configuredWord
                    );
                    continue;
                }

                final Object modeValue = configuredWord.get("mode");
                final MatchMode mode =
                        parseMatchMode(word, modeValue);

                addBlacklistedWord(result, word, mode);
                continue;
            }

            logger.warning(
                    "Ignoring invalid chat-filter entry: " + entry
            );
        }

        return List.copyOf(result);
    }

    private MatchMode parseMatchMode(
            String word,
            Object modeValue
    ) {
        if (!(modeValue instanceof String configuredMode)) {
            return MatchMode.CONTAINS;
        }

        try {
            return MatchMode.valueOf(
                    configuredMode.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            logger.warning(
                    "Invalid chat-filter mode '" + configuredMode
                            + "' for word '" + word
                            + "'. Using CONTAINS."
            );

            return MatchMode.CONTAINS;
        }
    }

    private void addBlacklistedWord(
            List<BlacklistedWord> result,
            String original,
            MatchMode mode
    ) {
        final String trimmed = original.trim();

        if (trimmed.isBlank()) {
            return;
        }

        final String normalized = TextNormalizer.normalize(trimmed);

        if (normalized.isBlank()) {
            logger.warning(
                    "Ignoring chat-filter word that normalizes to nothing: "
                            + trimmed
            );
            return;
        }

        result.add(
                new BlacklistedWord(
                        trimmed,
                        normalized,
                        mode
                )
        );
    }
}
