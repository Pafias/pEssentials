package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.events.PlayerAfkStatusChangedEvent;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// No action bar before 1.8, so unlike newer versions there's no constant "You are AFK" reminder
public class AfkManager implements Listener {

    private final pEssentials plugin;

    public AfkManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // Concurrent, as chat reads this from the async chat thread
    @Getter
    private final Set<UUID> afkPlayers = Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());

    public boolean isAfk(Player player) {
        return afkPlayers.contains(player.getUniqueId());
    }

    public void afk(Player player) {
        player.setMetadata("afk", new FixedMetadataValue(plugin, true));
        afkPlayers.add(player.getUniqueId());
        player.sendMessage(CC.t("&aYou are now &6AFK"));
        plugin.getServer().getPluginManager().callEvent(new PlayerAfkStatusChangedEvent(player, true));
    }

    public void unafk(Player player) {
        unafk(player, false);
    }

    public void unafk(Player player, boolean quit) {
        player.removeMetadata("afk", plugin);
        afkPlayers.remove(player.getUniqueId());
        if (!quit) {
            player.sendMessage(CC.t("&aYou are no longer &6AFK"));
            plugin.getServer().getPluginManager().callEvent(new PlayerAfkStatusChangedEvent(player, false));
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        // Only a message that's just a name can be about an AFK player, so look that name up instead of going through everyone AFK
        if (afkPlayers.isEmpty()) return;
        final Player player = Bukkit.getPlayerExact(event.getMessage().trim());
        if (player != null && isAfk(player))
            event.getPlayer().sendMessage(CC.t("&9&o" + player.getName() + " &7&ois AFK and may not respond."));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (isAfk(event.getPlayer()))
            unafk(event.getPlayer(), true);
    }

    public void shutdown() {
        // Through the online players, there's no looking up players by UUID before 1.7.5
        for (Player player : plugin.getServer().getOnlinePlayers())
            if (isAfk(player))
                unafk(player, true);
    }

}
