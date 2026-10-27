package me.pafias.pessentials.listeners;

import lombok.Getter;
import lombok.Setter;
import me.pafias.pessentials.chatfilter.BlacklistedWord;
import me.pafias.pessentials.chatfilter.ChatFilter;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.JoinReminder;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.scheduler.BukkitTask;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.regex.Pattern;

public class BadPeopleListener implements Listener {

    private final pEssentials plugin;

    public BadPeopleListener(pEssentials plugin) {
        this.plugin = plugin;

        final ConfigurationSection config = plugin.getConfig().getConfigurationSection("bad_people_filter");
        usernameCheck = config.getBoolean("username_check");
        movementVerification = config.getBoolean("movement_verification");
        antiAdvertisingEnabled = config.getBoolean("anti_advertising.enabled");
        antiAdvertisingShadowDisallow = config.getBoolean("anti_advertising.shadow_disallow");
        antiSpamEnabled = config.getBoolean("anti_spam.enabled");
        antiSpamAutoMute = config.getBoolean("anti_spam.auto_mute");

        MAX_MESSAGES = config.getInt("anti_spam.max_messages", 12);
        TIME_PERIOD = config.getInt("anti_spam.time_period_millis", 5000);
        MUTE_DURATION = config.getInt("anti_spam.mute_duration_millis", 10000);
        usernamePattern = Pattern.compile(config.getString("username_regex"));
        advertisingPattern1 = Pattern.compile(config.getString("anti_advertising.regex1"));
        advertisingPattern2 = Pattern.compile(config.getString("anti_advertising.regex2"));

        chatFilterEnabled = config.getBoolean("chat_filter.enabled");
        chatFilterShadowDisallow = config.getBoolean("chat_filter.shadow_disallow");
        chatFilterNotifyStaff = config.getBoolean("chat_filter.notify_staff");
        chatFilter = new ChatFilter(config.getConfigurationSection("chat_filter"), plugin.getLogger());

        autoMuteEnabled = config.getBoolean("chat_filter.auto_mute.enabled");
        autoMuteAttempts = Math.max(1, config.getInt("chat_filter.auto_mute.attempts", 3));
        autoMuteWindow = config.getLong("chat_filter.auto_mute.window_seconds", 300) * 1000;
        autoMuteDuration = config.getLong("chat_filter.auto_mute.mute_seconds", 300) * 1000;
        final Set<String> blockedCommands = new HashSet<>();
        for (final String blocked : config.getStringList("chat_filter.auto_mute.blocked_commands"))
            blockedCommands.add(blocked.toLowerCase(Locale.ROOT));
        autoMuteBlockedCommands = Collections.unmodifiableSet(blockedCommands);
        mutedBypassMessage = config.getString("chat_filter.auto_mute.muted_bypass_message",
                "&cYou are muted, and trying to get around the filter won't help you.");
    }

    private final boolean usernameCheck;
    private final boolean movementVerification;
    private final boolean antiAdvertisingEnabled, antiAdvertisingShadowDisallow;
    private final boolean antiSpamEnabled, antiSpamAutoMute;

    private final Pattern usernamePattern;
    private final Pattern advertisingPattern1;
    private final Pattern advertisingPattern2;

    private final boolean chatFilterEnabled, chatFilterShadowDisallow, chatFilterNotifyStaff;
    private final ChatFilter chatFilter;

    private final boolean autoMuteEnabled;
    private final int autoMuteAttempts;
    private final long autoMuteWindow, autoMuteDuration;
    private final Set<String> autoMuteBlockedCommands;
    private final String mutedBypassMessage;

    // Chat events are async, so these need to be thread safe
    private final Map<UUID, Deque<Long>> filterAttempts = new ConcurrentHashMap<>();
    private final Map<UUID, Long> filterMutes = new ConcurrentHashMap<>();

    private final Map<UUID, BukkitTask> toVerify = new HashMap<>();

    private final Map<UUID, PlayerChatData> chatData = new HashMap<>();

    private int MAX_MESSAGES = 12;
    private long TIME_PERIOD = 5000;
    private long MUTE_DURATION = 10000;

    private static final String PERMISSION = "essentials.staffchat";

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMutedChat(AsyncPlayerChatEvent event) {
        final Player player = event.getPlayer();
        final long remaining = remainingMute(player.getUniqueId());
        if (remaining <= 0) return;
        event.setCancelled(true);

        // Still trying blocked words while muted gets the pointed treatment instead of the timer
        if (chatFilter.findBlacklistedWord(event.getMessage()) != null) {
            final User user = plugin.getSM().getUserManager().getUser(player);
            try {
                if (user == null) throw new IllegalStateException("No user");
                user.crash();
            } catch (IllegalStateException ex) {
                // Crashing needs particles that old versions don't have
                player.sendMessage(LCC.t(mutedBypassMessage));
            }
        } else
            player.sendMessage(LCC.t("&cYou are muted for another " + formatDuration(remaining) + "."));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMutedCommand(PlayerCommandPreprocessEvent event) {
        String command = event.getMessage().substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        // minecraft:msg, essentials:tell, ...
        command = command.substring(command.indexOf(':') + 1);
        if (!autoMuteBlockedCommands.contains(command)) return;
        final long remaining = remainingMute(event.getPlayer().getUniqueId());
        if (remaining <= 0) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(LCC.t("&cYou are muted for another " + formatDuration(remaining) + "."));
    }

    /**
     * Puts back a mute remembered from an earlier session, so logging out or switching servers doesn't get around it.
     */
    public void restoreMute(Player player, long mutedUntil) {
        final long remaining = mutedUntil - System.currentTimeMillis();
        if (remaining <= 0) return;
        filterMutes.put(player.getUniqueId(), mutedUntil);
        JoinReminder.send(player, LCC.t("&cYou are still muted for another " + formatDuration(remaining) + "."));
    }

    private long remainingMute(UUID uuid) {
        final Long until = filterMutes.get(uuid);
        if (until == null) return 0;
        final long remaining = until - System.currentTimeMillis();
        if (remaining <= 0)
            filterMutes.remove(uuid);
        return remaining;
    }

    /**
     * Counts a blocked message and mutes the player once they hit the limit within the time window.
     */
    private void recordFilterAttempt(Player player) {
        final long now = System.currentTimeMillis();
        final Deque<Long> attempts = filterAttempts.computeIfAbsent(player.getUniqueId(), uuid -> new ArrayDeque<>());
        synchronized (attempts) {
            attempts.addLast(now);
            while (!attempts.isEmpty() && attempts.peekFirst() < now - autoMuteWindow)
                attempts.pollFirst();
            if (attempts.size() < autoMuteAttempts) return;
            attempts.clear();
        }

        filterMutes.put(player.getUniqueId(), now + autoMuteDuration);
        plugin.getSM().getRedisStore().setMutedUntil(player.getUniqueId(), now + autoMuteDuration);
        final String duration = formatDuration(autoMuteDuration);
        player.sendMessage(LCC.t("&cYou have been muted for " + duration + " for repeatedly trying to bypass the chat filter."));

        final String notification = LCC.t("&cPlayer &b" + player.getName() + " &chas been muted for " + duration + " for repeatedly trying to bypass the chat filter.");
        Bukkit.getConsoleSender().sendMessage(notification);
        if (chatFilterNotifyStaff)
            for (Player staff : RandomUtils.getStaffOnline(PERMISSION))
                staff.sendMessage(notification);
    }

    private static String formatDuration(long millis) {
        final long seconds = (millis + 999) / 1000;
        if (seconds < 60) return seconds + "s";
        return seconds % 60 == 0 ? (seconds / 60) + "m" : (seconds / 60) + "m " + (seconds % 60) + "s";
    }

    @EventHandler(ignoreCancelled = true)
    public void onProfanity(AsyncPlayerChatEvent event) {
        if (!chatFilterEnabled) return;

        final Player player = event.getPlayer();

        if (player.hasPermission("essentials.bypass.chatfilter"))
            return;

        final String original = event.getMessage();
        final BlacklistedWord match = chatFilter.findBlacklistedWord(original);

        if (match != null) {
            if (chatFilterShadowDisallow) {
                event.getRecipients().retainAll(Collections.singleton(player));
            } else {
                event.setCancelled(true);
                player.sendMessage(LCC.t("&cYou cannot say that!"));
            }

            if (chatFilterNotifyStaff) {
                Bukkit.getConsoleSender().sendMessage(LCC.t("&cPlayer &b" + player.getName() + " &ctried using a blacklisted word: &e" + match.original() + " &7&o(") + original + LCC.t("&7&o)"));
                for (Player staff : RandomUtils.getStaffOnline(PERMISSION))
                    notifyStaff(staff, player, original);
            }

            if (autoMuteEnabled)
                recordFilterAttempt(player);
        }
    }

    // The message itself is only shown on hover, through the BungeeCord chat API that every Spigot since 1.8 has
    private static void notifyStaff(Player staff, Player player, String original) {
        final TextComponent notification = new TextComponent(TextComponent.fromLegacyText(LCC.t("&cPlayer &b" + player.getName() + " &ctried using a blacklisted word. ")));
        final TextComponent hover = new TextComponent(TextComponent.fromLegacyText(LCC.t("&7&ohover to see")));
        hover.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{new TextComponent(original)}));
        notification.addExtra(hover);
        try {
            staff.spigot().sendMessage(notification);
        } catch (Throwable t) {
            staff.sendMessage(LCC.t("&cPlayer &b" + player.getName() + " &ctried using a blacklisted word: &7&o") + original);
        }
    }

    private boolean isValidUsername(String username) {
        if (username.length() < 2 || username.length() > 16)
            return false;
        return usernamePattern.matcher(username).matches();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (usernameCheck) {
            final String playerName = event.getName();
            if (!isValidUsername(playerName)) {
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, "Invalid username. Your name must be 3-16 characters long and contain only letters, numbers, and underscores.");
                plugin.getLogger().log(Level.INFO, String.format("%s attempted to join with the invalid username %s", event.getAddress().getHostAddress(), playerName));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onJoin(PlayerJoinEvent event) {
        if (movementVerification) {
            final UUID playerUUID = event.getPlayer().getUniqueId();
            final String playerName = event.getPlayer().getName();
            final BukkitTask verificationTask = Tasks.runLaterAsync(30 * 20, () -> {
                if (toVerify.containsKey(playerUUID)) {
                    event.getPlayer().kickPlayer(me.pafias.putils.LCC.t("&cFailed to verify your account."));
                    plugin.getLogger().log(Level.INFO, String.format("Player %s has been disallowed login due to failed verification.", playerName));
                }
                toVerify.remove(playerUUID);
            });
            toVerify.put(playerUUID, verificationTask);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!movementVerification) return;
        final UUID playerUUID = event.getPlayer().getUniqueId();
        final BukkitTask task = toVerify.remove(playerUUID);
        if (task != null) {
            task.cancel();
            plugin.getLogger().log(Level.INFO, String.format("Player %s has been verified by movement.", event.getPlayer().getName()));
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onChat(AsyncPlayerChatEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();

        // No talking when unverified
        if (toVerify.containsKey(uuid)) {
            event.getRecipients().removeIf(p -> !p.equals(event.getPlayer()));
            plugin.getLogger().log(Level.INFO, String.format("Player %s tried to chat before verification. Message hidden.", event.getPlayer().getName()));
            return;
        }

        // Anti advertising
        if (antiAdvertisingEnabled && !event.getPlayer().hasPermission("essentials.bypass.advertising")) {
            final String message = event.getMessage().toLowerCase();
            if (advertisingPattern1.matcher(message).matches() ||
                    advertisingPattern2.matcher(message).matches()) {
                if (antiAdvertisingShadowDisallow) {
                    event.getRecipients().removeIf(p -> !p.equals(event.getPlayer()));
                } else {
                    event.setCancelled(true);
                    event.getPlayer().sendMessage(me.pafias.putils.LCC.t("&cYou are not allowed to say that"));
                }
                plugin.getLogger().info(String.format("Player %s attempted to advertise in chat. Message blocked: %s", event.getPlayer().getName(), message));
                return;
            }
        }

        // Anti spam

        if (!antiSpamEnabled || event.getPlayer().hasPermission("essentials.bypass.antispam"))
            return;

        final PlayerChatData data = chatData.getOrDefault(uuid, new PlayerChatData());
        final long currentTime = System.currentTimeMillis();
        data.addMessageTime(currentTime);
        data.cleanupMessages(currentTime - TIME_PERIOD);

        if (data.isMuted()) {
            if (currentTime > data.getMuteEndTime()) {
                data.setMuted(false);
            } else {
                event.setCancelled(true);
                event.getPlayer().sendMessage(me.pafias.putils.LCC.t("&cYou are currently on cooldown for spamming."));
                return;
            }
        }

        if (data.getMessageCount() > MAX_MESSAGES) {
            if (antiSpamAutoMute) {
                data.setMuted(true);
                data.setMuteEndTime(currentTime + MUTE_DURATION);
            }
            event.setCancelled(true);
            event.getPlayer().sendMessage(me.pafias.putils.LCC.t("&cYou have been muted for " + (MUTE_DURATION / 1000) + " seconds due to spamming."));
        } else if (data.getMessageCount() == MAX_MESSAGES || data.getMessageCount() == MAX_MESSAGES - 1) {
            event.getPlayer().sendMessage(LCC.t("&e&oPlease slow down, you are sending messages too quickly!"));
        }

        chatData.put(uuid, data);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();
        toVerify.remove(uuid);
        chatData.remove(uuid);
    }

    private static class PlayerChatData {

        @Setter
        @Getter
        private long muteEndTime;

        @Setter
        @Getter
        private boolean muted;

        private final Map<Long, Integer> messageTimestamps;

        public PlayerChatData() {
            this.muted = false;
            this.messageTimestamps = new HashMap<>();
        }

        public void addMessageTime(long time) {
            messageTimestamps.put(time, messageTimestamps.getOrDefault(time, 0) + 1);
        }

        public void cleanupMessages(long threshold) {
            messageTimestamps.keySet().removeIf(time -> time < threshold);
        }

        public int getMessageCount() {
            return messageTimestamps.values().stream().mapToInt(Integer::intValue).sum();
        }

    }

}
