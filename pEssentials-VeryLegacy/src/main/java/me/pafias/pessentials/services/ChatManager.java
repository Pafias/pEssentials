package me.pafias.pessentials.services;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-wide chat controls: muting public chat and slow mode.
 */
public class ChatManager implements Listener {

    public static final String BYPASS_PERMISSION = "essentials.chat.bypass";
    private static final String STAFFCHAT_PERMISSION = "essentials.staffchat";

    private final pEssentials plugin;

    // Chat events are async, so these need to be thread safe
    private volatile boolean muted;
    private volatile int slowSeconds;
    private final Map<UUID, Long> lastMessage = new ConcurrentHashMap<>();

    public ChatManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public int getSlowSeconds() {
        return slowSeconds;
    }

    public void setSlowSeconds(int seconds) {
        this.slowSeconds = Math.max(0, seconds);
        if (slowSeconds == 0)
            lastMessage.clear();
    }

    // LOW, so players already muted by the chat filter get that message instead
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        final Player player = event.getPlayer();
        if (player.hasPermission(BYPASS_PERMISSION) || isStaffchat(player, event.getMessage())) return;

        if (muted) {
            event.setCancelled(true);
            player.sendMessage(CC.t("&cChat is muted right now."));
            return;
        }

        final int slow = slowSeconds;
        if (slow <= 0) return;
        final Long last = lastMessage.get(player.getUniqueId());
        if (last == null) return;
        final long remaining = last + slow * 1000L - System.currentTimeMillis();
        if (remaining > 0) {
            event.setCancelled(true);
            player.sendMessage(CC.t("&cSlow mode is on. You can chat again in " + ((remaining + 999) / 1000) + "s."));
        }
    }

    // MONITOR, so only messages that actually went through start the slow mode cooldown.
    // Staff chat cancels the event, so it doesn't count
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChatSent(AsyncPlayerChatEvent event) {
        if (slowSeconds > 0)
            lastMessage.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastMessage.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Whether ChatListener will send this to staff chat. It handles that later on the same event, so it has to be let through here.
     */
    private boolean isStaffchat(Player player, String message) {
        if (message.startsWith("#") && player.hasPermission(STAFFCHAT_PERMISSION)) return true;
        final User user = plugin.getSM().getUserManager().getUser(player);
        return user != null && user.isInStaffchat() && !message.startsWith("!");
    }

}
