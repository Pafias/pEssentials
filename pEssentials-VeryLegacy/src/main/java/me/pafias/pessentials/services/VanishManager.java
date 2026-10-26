package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.events.PlayerUnvanishedEvent;
import me.pafias.pessentials.events.PlayerVanishedEvent;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.redis.RedisStore;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class VanishManager implements Listener {

    private final pEssentials plugin;

    public VanishManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // Concurrent, as server list pings read this from the network thread
    @Getter
    private final Set<Player> vanishedPlayers = Collections.newSetFromMap(new ConcurrentHashMap<Player, Boolean>());

    public boolean isVanished(Player player) {
        return vanishedPlayers.contains(player);
    }

    public void vanish(Player player) {
        vanish(player, false);
    }

    public void vanish(Player player, boolean silent) {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p != player && !p.hasPermission("essentials.vanish.bypass"))
                p.hidePlayer(player);
        }
        player.setMetadata("vanished", new FixedMetadataValue(plugin, true));
        vanishedPlayers.add(player);
        plugin.getSM().getRedisStore().setFlag(player.getName(), RedisStore.Flag.VANISHED, true);
        if (!silent)
            player.sendMessage(CC.t("&6Vanish: &aON"));
        plugin.getServer().getPluginManager().callEvent(new PlayerVanishedEvent(player));
    }

    public void unvanish(Player player) {
        unvanish(player, false);
    }

    public void unvanish(Player player, boolean silent) {
        unvanish(player, silent, true);
    }

    /**
     * @param remember false when only cleaning up (shutting down), so they're still vanished next time they join
     */
    private void unvanish(Player player, boolean silent, boolean remember) {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            p.showPlayer(player);
        }
        player.removeMetadata("vanished", plugin);
        vanishedPlayers.remove(player);
        if (remember)
            plugin.getSM().getRedisStore().setFlag(player.getName(), RedisStore.Flag.VANISHED, false);
        if (!silent)
            player.sendMessage(CC.t("&6Vanish: &cOFF"));
        plugin.getServer().getPluginManager().callEvent(new PlayerUnvanishedEvent(player));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (vanishedPlayers.isEmpty()) return;
        for (Player player : vanishedPlayers) {
            if (player != null && !player.equals(event.getPlayer())) {
                if (!event.getPlayer().hasPermission("essentials.vanish.bypass"))
                    event.getPlayer().hidePlayer(player);
            }
        }
    }

    // Without ProtocolLib the server list is cleaned up here instead, on versions that let plugins do that.
    // Removing players through the iterator also takes them off the player count
    @EventHandler
    @SuppressWarnings("unchecked")
    public void onPing(ServerListPingEvent event) {
        if (plugin.getSM().getPacketManager() != null || vanishedPlayers.isEmpty()) return;
        // Only Iterable from 1.7 on, and 1.6 has nothing to hide players with
        if (!(((Object) event) instanceof Iterable)) return;
        try {
            final Iterator<Player> iterator = ((Iterable<Player>) (Object) event).iterator();
            while (iterator.hasNext())
                if (vanishedPlayers.contains(iterator.next()))
                    iterator.remove();
        } catch (UnsupportedOperationException ignored) {
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Not unvanished, that would show them to everyone right before they leave.
        // The server forgets who they were hidden from by itself once they're gone
        if (isVanished(event.getPlayer()))
            forget(event.getPlayer());
    }

    private void forget(Player player) {
        player.removeMetadata("vanished", plugin);
        vanishedPlayers.remove(player);
    }

    public void shutdown() {
        final boolean stopping = RandomUtils.isServerStopping();
        // A copy, as unvanishing removes players from the set
        for (Player player : new HashSet<>(vanishedPlayers)) {
            // When the server is stopping everyone gets kicked anyway, so they're never shown
            if (stopping)
                forget(player);
            else
                unvanish(player, false, false);
        }
    }

}
