package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.events.PlayerAfkStatusChangedEvent;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AfkManager implements Listener {

    private final pEssentials plugin;

    private static final FixedMetadataValue AFK_META = new FixedMetadataValue(pEssentials.get(), true);

    public AfkManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // Concurrent, as chat reads this from the async chat thread
    @Getter
    private final Set<UUID> afkPlayers = ConcurrentHashMap.newKeySet();

    private final Map<UUID, BukkitTask> afkTasks = new HashMap<>();

    public boolean isAfk(Player player) {
        return afkPlayers.contains(player.getUniqueId());
    }

    public void afk(Player player) {
        player.setMetadata("afk", AFK_META);
        afkPlayers.add(player.getUniqueId());
        afkTasks.put(player.getUniqueId(), Tasks.runRepeatingSync(20, 30, () -> {
            Reflection.sendActionbar(player, LCC.t("&6&lYou are AFK."));
        }));
        player.sendMessage(LCC.t("&aYou are now &6AFK"));
        plugin.getServer().getPluginManager().callEvent(new PlayerAfkStatusChangedEvent(player, true));
    }

    public void unafk(Player player) {
        unafk(player, false);
    }

    public void unafk(Player player, boolean quit) {
        player.removeMetadata("afk", plugin);
        afkPlayers.remove(player.getUniqueId());
        final BukkitTask task = afkTasks.remove(player.getUniqueId());
        if (task != null)
            task.cancel();
        if (!quit) {
            player.sendMessage(LCC.t("&aYou are no longer &6AFK"));
            Reflection.sendActionbar(player, LCC.t("&aYou are no longer AFK. Welcome back!"));
            plugin.getServer().getPluginManager().callEvent(new PlayerAfkStatusChangedEvent(player, false));
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        // Only a message that's just a name can be about an AFK player, so look that name up instead of going through everyone AFK
        if (afkPlayers.isEmpty()) return;
        final Player player = Bukkit.getPlayerExact(event.getMessage().trim());
        if (player != null && isAfk(player))
            event.getPlayer().sendMessage(LCC.t("&9&o" + player.getName() + " &7&ois AFK and may not respond."));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (isAfk(event.getPlayer()))
            unafk(event.getPlayer(), true);
    }

    public void shutdown() {
        // A copy, as unafk removes players from the set
        for (UUID afk : new HashSet<>(afkPlayers)) {
            final Player player = Bukkit.getPlayer(afk);
            if (player != null)
                unafk(player, true);
        }
    }

}
