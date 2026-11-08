package me.pafias.pessentials.listeners;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.UUID;

/**
 * Leaves vanished players out of the server list when packetevents isn't there to do it.
 * Its own listener, as the API it needs is missing on older servers, and one unknown type fails a whole listener.
 */
public class VanishPingListener implements Listener {

    private final Set<UUID> vanishedPlayers;

    public VanishPingListener(Set<UUID> vanishedPlayers) {
        this.vanishedPlayers = vanishedPlayers;
    }

    @EventHandler
    public void onPing(PaperServerListPingEvent event) {
        if (vanishedPlayers.isEmpty()) return;
        event.getListedPlayers().removeIf(listed -> vanishedPlayers.contains(listed.id()));
        event.setNumPlayers(Math.max(0, event.getNumPlayers() - vanishedPlayers.size()));
    }

}
