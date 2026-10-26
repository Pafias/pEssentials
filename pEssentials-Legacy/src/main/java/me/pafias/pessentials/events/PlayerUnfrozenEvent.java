package me.pafias.pessentials.events;

import me.pafias.pessentials.objects.User;
import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public class PlayerUnfrozenEvent extends PlayerEvent {

    // Bukkit finds the listeners through the static getHandlerList(), so this has to be shared by every instance
    private static final HandlerList HANDLERS = new HandlerList();

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    private final User unfrozen;
    private final CommandSender unfreezer;

    /***
     * This event is called when a player gets unfrozen
     * @param unfrozen:  the user who got unfrozen
     * @param unfreezer: the command sender that executed the command
     */
    public PlayerUnfrozenEvent(User unfrozen, CommandSender unfreezer) {
        super(unfrozen.getPlayer());
        this.unfrozen = unfrozen;
        this.unfreezer = unfreezer;
    }

    public User getUnfrozen() {
        return unfrozen;
    }

    public CommandSender getUnfreezer() {
        return unfreezer;
    }

}
