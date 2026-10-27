package me.pafias.pessentials.listeners;

import lombok.Getter;
import lombok.Setter;
import me.pafias.pessentials.chatfilter.BlacklistedWord;
import me.pafias.pessentials.chatfilter.ChatFilter;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.ChatUtil;
import me.pafias.pessentials.util.JoinReminder;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import javax.annotation.RegEx;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Level;

public class BadPeopleListener implements Listener {

    private final pEssentials plugin;

    private final ConfigurationSection config;

    public BadPeopleListener(pEssentials plugin) {
        this.plugin = plugin;
        config = plugin.getConfig().getConfigurationSection("bad_people_filter");
        MAX_MESSAGES = config.getInt("anti_spam.max_messages", 12);
        TIME_PERIOD = config.getInt("anti_spam.time_period_millis", 5000);
        MUTE_DURATION = config.getInt("anti_spam.mute_duration_millis", 10000);
        usernameRegex = config.getString("username_regex");
        regex1 = config.getString("anti_advertising.regex1");
        regex2 = config.getString("anti_advertising.regex2");

        chatFilterEnabled = config.getBoolean("chat_filter.enabled", false);
        chatFilterShadowDisallow = config.getBoolean("chat_filter.shadow_disallow");
        chatFilterNotifyStaff = config.getBoolean("chat_filter.notify_staff", true);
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

    private final boolean chatFilterEnabled, chatFilterShadowDisallow, chatFilterNotifyStaff;
    private final ChatFilter chatFilter;

    private final boolean autoMuteEnabled;
    private final int autoMuteAttempts;
    private final long autoMuteWindow, autoMuteDuration;
    private final Set<String> autoMuteBlockedCommands;
    private final String mutedBypassMessage;

    // Chat events are async, so these need to be thread safe
    private final ConcurrentMap<UUID, Deque<Long>> filterAttempts = new ConcurrentHashMap<>();
    private final Map<UUID, Long> filterMutes = new ConcurrentHashMap<>();

    @RegEx
    private final String usernameRegex;
    @RegEx
    private final String regex1;
    @RegEx
    private final String regex2;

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
                user.crash();
            } catch (Throwable t) {
                player.sendMessage(CC.t(mutedBypassMessage));
            }
        } else
            player.sendMessage(CC.t("&cYou are muted for another " + formatDuration(remaining) + "."));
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
        event.getPlayer().sendMessage(CC.t("&cYou are muted for another " + formatDuration(remaining) + "."));
    }

    /**
     * Puts back a mute remembered from an earlier session, so logging out or switching servers doesn't get around it.
     */
    public void restoreMute(Player player, long mutedUntil) {
        final long remaining = mutedUntil - System.currentTimeMillis();
        if (remaining <= 0) return;
        filterMutes.put(player.getUniqueId(), mutedUntil);
        JoinReminder.send(player, CC.t("&cYou are still muted for another " + formatDuration(remaining) + "."));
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
        Deque<Long> attempts = filterAttempts.get(player.getUniqueId());
        if (attempts == null) {
            final Deque<Long> created = new ArrayDeque<>();
            attempts = filterAttempts.putIfAbsent(player.getUniqueId(), created);
            if (attempts == null) attempts = created;
        }
        synchronized (attempts) {
            attempts.addLast(now);
            while (!attempts.isEmpty() && attempts.peekFirst() < now - autoMuteWindow)
                attempts.pollFirst();
            if (attempts.size() < autoMuteAttempts) return;
            attempts.clear();
        }

        filterMutes.put(player.getUniqueId(), now + autoMuteDuration);
        plugin.getSM().getRedisStore().setMutedUntil(player.getName(), now + autoMuteDuration);
        final String duration = formatDuration(autoMuteDuration);
        player.sendMessage(CC.t("&cYou have been muted for " + duration + " for repeatedly trying to bypass the chat filter."));

        final String notification = CC.t("&cPlayer &b" + player.getName() + " &chas been muted for " + duration + " for repeatedly trying to bypass the chat filter.");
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
                player.sendMessage(CC.t("&cYou cannot say that!"));
            }

            if (chatFilterNotifyStaff) {
                Bukkit.getConsoleSender().sendMessage(CC.t("&cPlayer &b" + player.getName() + " &ctried using a blacklisted word: &e" + match.original() + " &7&o(") + original + CC.t("&7&o)"));
                // The message itself is only shown on hover, sent as raw JSON chat since there's no chat component API yet
                final String json = "{\"text\":" + ChatUtil.jsonString(CC.t("&cPlayer &b" + player.getName() + " &ctried using a blacklisted word. "))
                        + ",\"extra\":[{\"text\":" + ChatUtil.jsonString(CC.t("&7&ohover to see"))
                        + ",\"hoverEvent\":{\"action\":\"show_text\",\"value\":" + ChatUtil.jsonString(original) + "}}]}";
                for (Player staff : RandomUtils.getStaffOnline(PERMISSION))
                    if (!ChatUtil.sendJson(staff, json))
                        staff.sendMessage(CC.t("&cPlayer &b" + player.getName() + " &ctried using a blacklisted word: &7&o") + original);
            }

            if (autoMuteEnabled)
                recordFilterAttempt(player);
        }
    }

    private boolean isValidUsername(String username) {
        if (username.length() < 2 || username.length() > 16)
            return false;
        return username.matches(usernameRegex);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        final String playerName = event.getName();

        if (config.getBoolean("username_check")) {
            if (!isValidUsername(playerName)) {
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, "Invalid username. Your name must be 3-16 characters long and contain only letters, numbers, and underscores.");
                plugin.getLogger().log(Level.INFO, String.format("%s attempted to join with the invalid username %s", event.getAddress().getHostAddress(), playerName));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onJoin(final PlayerJoinEvent event) {
        final UUID playerUUID = event.getPlayer().getUniqueId();
        final String playerName = event.getPlayer().getName();
        if (config.getBoolean("movement_verification")) {
            final BukkitTask verificationTask = Tasks.runLaterAsync(30 * 20, new BukkitRunnable() {
                @Override
                public void run() {
                    if (toVerify.containsKey(playerUUID)) {
                        event.getPlayer().kickPlayer(CC.t("&cFailed to verify your account."));
                        plugin.getLogger().log(Level.INFO, String.format("Player %s has been disallowed login due to failed verification.", playerName));
                    }
                    toVerify.remove(playerUUID);
                }
            });
            toVerify.put(playerUUID, verificationTask);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!config.getBoolean("movement_verification")) return;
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
            for (Player p : event.getRecipients()) {
                if (!p.equals(event.getPlayer()))
                    event.getRecipients().remove(p);
            }
            plugin.getLogger().log(Level.INFO, String.format("Player %s tried to chat before verification. Message hidden.", event.getPlayer().getName()));
            return;
        }

        // Anti advertising
        if (config.getBoolean("anti_advertising.enabled") && !event.getPlayer().hasPermission("essentials.bypass.advertising")) {
            final String message = event.getMessage().toLowerCase();
            if (message.matches(regex1) ||
                    message.matches(regex2)) {
                if (config.getBoolean("anti_advertising.shadow_disallow")) {
                    for (Player p : event.getRecipients()) {
                        if (!p.equals(event.getPlayer()))
                            event.getRecipients().remove(p);
                    }
                } else {
                    event.setCancelled(true);
                    event.getPlayer().sendMessage(CC.t("&cYou are not allowed to say that"));
                }
                plugin.getLogger().log(Level.INFO, String.format("Player %s attempted to advertise in chat. Message blocked: %s", event.getPlayer().getName(), message));
                return;
            }
        }

        // Anti spam

        if (!config.getBoolean("anti_spam.enabled") || event.getPlayer().hasPermission("essentials.bypass.antispam"))
            return;

        PlayerChatData data = chatData.get(uuid);
        if (data == null)
            data = new PlayerChatData();
        final long currentTime = System.currentTimeMillis();
        data.addMessageTime(currentTime);
        data.cleanupMessages(currentTime - TIME_PERIOD);

        if (data.isMuted()) {
            if (currentTime > data.getMuteEndTime()) {
                data.setMuted(false);
            } else {
                event.setCancelled(true);
                event.getPlayer().sendMessage(CC.t("&cYou are currently on cooldown for spamming."));
                return;
            }
        }

        if (data.getMessageCount() > MAX_MESSAGES) {
            if (config.getBoolean("anti_spam.auto_mute")) {
                data.setMuted(true);
                data.setMuteEndTime(currentTime + MUTE_DURATION);
            }
            event.setCancelled(true);
            event.getPlayer().sendMessage(CC.t("&cYou have been muted for " + (MUTE_DURATION / 1000) + " seconds due to spamming."));
        } else if (data.getMessageCount() == MAX_MESSAGES || data.getMessageCount() == MAX_MESSAGES - 1) {
            event.getPlayer().sendMessage(CC.t("&e&oPlease slow down, you are sending messages too quickly!"));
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
            if (!messageTimestamps.containsKey(time))
                messageTimestamps.put(time, 0);
            messageTimestamps.put(time, messageTimestamps.get(time) + 1);
        }

        public void cleanupMessages(long threshold) {
            for (long time : messageTimestamps.keySet()) {
                if (time < threshold)
                    messageTimestamps.remove(time);
            }
        }

        public int getMessageCount() {
            int sum = 0;
            for (int i : messageTimestamps.values()) {
                sum += i;
            }
            return sum;
        }

    }

}
