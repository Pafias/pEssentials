package me.pafias.pessentials.chatfilter;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public class ChatFilter {

    private static final FilterCandidates.NameLookup ONLINE_PLAYERS = new FilterCandidates.NameLookup() {
        @Override
        public boolean isPlayerName(String name) {
            return Bukkit.getPlayerExact(name) != null;
        }
    };

    private final Logger logger;
    private final List<BlacklistedWord> blacklistedWords;
    private final Set<String> allowedWords;

    /**
     * @param config the {@code chat_filter} config section
     */
    public ChatFilter(ConfigurationSection config, Logger logger) {
        this.logger = logger;
        blacklistedWords = loadBlacklistedWords(config);
        final Set<String> allowed = new HashSet<>();
        for (final String word : config.getStringList("allowed_words")) {
            final String letters = TextNormalizer.letters(word);
            if (!letters.isEmpty())
                allowed.add(letters);
        }
        allowedWords = Collections.unmodifiableSet(allowed);
    }

    /**
     * @return the first blacklisted word found in the message, or null if it's clean
     */
    public BlacklistedWord findBlacklistedWord(String message) {
        final FilterCandidates candidates = FilterCandidates.of(message, allowedWords, ONLINE_PLAYERS);

        for (final BlacklistedWord word : blacklistedWords) {
            if (word.matches(candidates)) {
                return word;
            }
        }

        return null;
    }

    private List<BlacklistedWord> loadBlacklistedWords(ConfigurationSection config) {
        final List<?> configuredWords = config.getList("blacklisted_words", Collections.emptyList());
        final List<BlacklistedWord> result = new ArrayList<>();
        for (final Object entry : configuredWords) {
            if (entry instanceof String) {
                addBlacklistedWord(result, (String) entry, MatchMode.CONTAINS);
                continue;
            }
            if (entry instanceof Map) {
                final Map<?, ?> configuredWord = (Map<?, ?>) entry;
                final Object wordValue = configuredWord.get("word");
                if (!(wordValue instanceof String)) {
                    logger.warning("Ignoring chat-filter entry without a valid word: " + configuredWord);
                    continue;
                }
                final String word = (String) wordValue;
                addBlacklistedWord(result, word, parseMatchMode(word, configuredWord.get("mode")));
                continue;
            }
            logger.warning("Ignoring invalid chat-filter entry: " + entry);
        }
        return Collections.unmodifiableList(result);
    }

    private MatchMode parseMatchMode(String word, Object modeValue) {
        if (!(modeValue instanceof String))
            return MatchMode.CONTAINS;
        final String configuredMode = (String) modeValue;
        try {
            return MatchMode.valueOf(configuredMode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            logger.warning("Invalid chat-filter mode '" + configuredMode + "' for word '" + word + "'. Using CONTAINS.");
            return MatchMode.CONTAINS;
        }
    }

    private void addBlacklistedWord(List<BlacklistedWord> result, String original, MatchMode mode) {
        final String trimmed = original.trim();
        if (trimmed.isEmpty())
            return;
        final String normalized = TextNormalizer.normalize(trimmed);
        if (normalized.trim().isEmpty()) {
            logger.warning("Ignoring chat-filter word that normalizes to nothing: " + trimmed);
            return;
        }
        result.add(new BlacklistedWord(trimmed, normalized, mode));
    }
}
