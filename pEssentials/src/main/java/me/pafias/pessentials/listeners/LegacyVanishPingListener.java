package me.pafias.pessentials.listeners;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.UUID;

/**
 * {@link VanishPingListener} for older servers, which only have the player sample.
 */
public class LegacyVanishPingListener implements Listener {

    private final Set<UUID> vanishedPlayers;

    public LegacyVanishPingListener(Set<UUID> vanishedPlayers) {
        this.vanishedPlayers = vanishedPlayers;
    }

    @EventHandler
    @SuppressWarnings("deprecation")
    public void onPing(PaperServerListPingEvent event) {
        if (vanishedPlayers.isEmpty()) return;
        // The set can't look up null, which profiles without an id have
        event.getPlayerSample().removeIf(profile -> profile.getId() != null && vanishedPlayers.contains(profile.getId()));
        event.setNumPlayers(Math.max(0, event.getNumPlayers() - vanishedPlayers.size()));
    }

}
