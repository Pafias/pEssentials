package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.events.PlayerUnvanishedEvent;
import me.pafias.pessentials.events.PlayerVanishedEvent;
import me.pafias.pessentials.listeners.VanishPacketListener;
import me.pafias.pessentials.listeners.VanishPacketListener_PE;
import me.pafias.pessentials.listeners.VanishPacketListener_PL;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.redis.RedisStore;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VanishManager implements Listener {

    private final pEssentials plugin;

    private final VanishPacketListener vanishPacketListener;

    private static final FixedMetadataValue VANISHED_META = new FixedMetadataValue(pEssentials.get(), true);

    public VanishManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        if (plugin.getServer().getPluginManager().isPluginEnabled("packetevents"))
            vanishPacketListener = new VanishPacketListener_PE(this);
        else if (plugin.getServer().getPluginManager().isPluginEnabled("ProtocolLib"))
            vanishPacketListener = new VanishPacketListener_PL(this);
        else vanishPacketListener = null;
    }

    // Concurrent, as server list pings read this from the network thread
    @Getter
    private final Set<UUID> vanishedPlayers = ConcurrentHashMap.newKeySet();

    public boolean isVanished(Player player) {
        return vanishedPlayers.contains(player.getUniqueId());
    }

    public void vanish(Player player) {
        vanish(player, false);
    }

    public void vanish(Player player, boolean silent) {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p != player && !p.hasPermission("essentials.vanish.bypass")) {
                p.hidePlayer(player);
            }
        }
        player.setMetadata("vanished", VANISHED_META);
        vanishedPlayers.add(player.getUniqueId());
        plugin.getSM().getRedisStore().setFlag(player.getUniqueId(), RedisStore.Flag.VANISHED, true);
        if (!silent)
            player.sendMessage(LCC.t("&6Vanish: &aON"));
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
        vanishedPlayers.remove(player.getUniqueId());
        if (remember)
            plugin.getSM().getRedisStore().setFlag(player.getUniqueId(), RedisStore.Flag.VANISHED, false);
        if (!silent)
            player.sendMessage(LCC.t("&6Vanish: &cOFF"));
        plugin.getServer().getPluginManager().callEvent(new PlayerUnvanishedEvent(player));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (vanishedPlayers.isEmpty()) return;
        for (final UUID uuid : vanishedPlayers) {
            if (!uuid.equals(event.getPlayer().getUniqueId())) {
                final Player player = plugin.getServer().getPlayer(uuid);
                if (player != null) {
                    if (!event.getPlayer().hasPermission("essentials.vanish.bypass"))
                        event.getPlayer().hidePlayer(player);
                }
            }
        }
    }

    // Without packetevents or ProtocolLib the server list is cleaned up here instead.
    // Removing players through the iterator also takes them off the player count
    @EventHandler
    public void onPing(ServerListPingEvent event) {
        if (vanishPacketListener != null || vanishedPlayers.isEmpty()) return;
        try {
            final Iterator<Player> iterator = event.iterator();
            while (iterator.hasNext())
                if (vanishedPlayers.contains(iterator.next().getUniqueId()))
                    iterator.remove();
        } catch (UnsupportedOperationException ignored) {
            // Some server versions don't let plugins hide players from the list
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
        vanishedPlayers.remove(player.getUniqueId());
    }

    public void shutdown() {
        final boolean stopping = RandomUtils.isServerStopping();
        // A copy, as unvanishing removes players from the set
        for (UUID vanished : new HashSet<>(vanishedPlayers)) {
            final Player player = Bukkit.getPlayer(vanished);
            if (player == null) continue;
            // When the server is stopping everyone gets kicked anyway, so they're never shown
            if (stopping)
                forget(player);
            else
                unvanish(player, false, false);
        }
        if (vanishPacketListener != null)
            vanishPacketListener.shutdown();
    }

}
