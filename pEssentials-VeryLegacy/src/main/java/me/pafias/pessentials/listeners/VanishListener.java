package me.pafias.pessentials.listeners;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedGameProfile;
import com.comphenix.protocol.wrappers.WrappedServerPing;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.services.VanishManager;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class VanishListener extends PacketAdapter {

    public VanishListener(pEssentials plugin, VanishManager vanishManager) {
        super(plugin, PacketType.Status.Server.OUT_SERVER_INFO);
        this.vanishManager = vanishManager;
    }

    private final VanishManager vanishManager;

    @Override
    public void onPacketSending(PacketEvent event) {
        if (vanishManager.getVanishedPlayers().isEmpty()) return;
        final PacketContainer packet = event.getPacket();
        final WrappedServerPing ping = packet.getServerPings().read(0);

        final Set<String> vanishedIds = new HashSet<>();
        for (Player vanished : vanishManager.getVanishedPlayers())
            vanishedIds.add(vanished.getUniqueId().toString());

        if (ping.getPlayers() != null) {
            final List<WrappedGameProfile> players = new ArrayList<>(ping.getPlayers());
            // Through the iterator, removing from the list while looping over it throws
            final Iterator<WrappedGameProfile> iterator = players.iterator();
            while (iterator.hasNext()) {
                final WrappedGameProfile profile = iterator.next();
                if (profile != null && vanishedIds.contains(profile.getId()))
                    iterator.remove();
            }
            ping.setPlayers(players);
        }
        ping.setPlayersOnline(Math.max(0, ping.getPlayersOnline() - vanishedIds.size()));

        packet.getServerPings().write(0, ping);
        event.setPacket(packet);
    }

}
