package me.pafias.pessentials.events;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public class PlayerAfkStatusChangedEvent extends PlayerEvent {

    // Bukkit finds the listeners through the static getHandlerList(), so this has to be shared by every instance
    private static final HandlerList HANDLERS = new HandlerList();

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    private final boolean isAfk;

    /***
     * This event is called when a player's AFK status changes
     * @param player:  the player whose AFK status changed
     * @param isAfk: whether the new status is now AFK
     */
    public PlayerAfkStatusChangedEvent(Player player, boolean isAfk) {
        super(player);
        this.isAfk = isAfk;
    }

    public boolean isAfk() {
        return isAfk;
    }

}
