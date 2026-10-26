package me.pafias.pessentials.listeners;

import me.pafias.pessentials.commands.modules.TellCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class DmListener implements Listener {

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        TellCommand.msg.remove(event.getPlayer().getUniqueId());
    }

}
