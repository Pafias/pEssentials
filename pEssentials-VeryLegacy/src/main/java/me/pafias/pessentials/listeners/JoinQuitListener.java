package me.pafias.pessentials.listeners;

import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JoinQuitListener implements Listener {

    private final pEssentials plugin;

    public JoinQuitListener(pEssentials plugin) {
        this.plugin = plugin;
        joinMessageEnabled = plugin.getConfig().getBoolean("join_message_enabled");
        joinMessage = plugin.getConfig().getString("join_message");
        firstTimeJoinMessage = plugin.getConfig().getString("join_message_first_time");
        quitMessageEnabled = plugin.getConfig().getBoolean("quit_message_enabled");
        quitMessage = plugin.getConfig().getString("quit_message");
    }

    private final boolean joinMessageEnabled, quitMessageEnabled;
    private final String joinMessage, firstTimeJoinMessage, quitMessage;

    @EventHandler
    public void onLogin(PlayerLoginEvent event) {
        plugin.getSM().getUserManager().addUser(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        // Staff who are still vanished from last time are vanished again at LOWEST, and shouldn't announce themselves
        if (!joinMessageEnabled || plugin.getSM().getVanishManager().isVanished(event.getPlayer()))
            event.setJoinMessage(null);
        else if (firstTimeJoinMessage != null && !firstTimeJoinMessage.isEmpty() && !event.getPlayer().hasPlayedBefore())
            event.setJoinMessage(CC.tf(firstTimeJoinMessage, event.getPlayer().getName()));
        else if (joinMessage != null && !joinMessage.isEmpty())
            event.setJoinMessage(CC.tf(joinMessage, event.getPlayer().getName()));
    }

    // LOWEST, so it runs before vanish is cleaned up for the quitting player
    @EventHandler(priority = EventPriority.LOWEST)
    public void quitMessage(PlayerQuitEvent event) {
        if (!quitMessageEnabled || plugin.getSM().getVanishManager().isVanished(event.getPlayer()))
            event.setQuitMessage(null);
        else if (quitMessage != null && !quitMessage.trim().isEmpty())
            event.setQuitMessage(CC.tf(quitMessage, event.getPlayer().getName()));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getSM().getUserManager().removeUser(event.getPlayer());
    }

}
