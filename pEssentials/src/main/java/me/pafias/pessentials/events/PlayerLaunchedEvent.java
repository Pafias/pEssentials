package me.pafias.pessentials.events;

import lombok.Getter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public class PlayerLaunchedEvent extends PlayerEvent {

    // Bukkit finds the listeners through the static getHandlerList(), so this has to be shared by every instance
    private static final HandlerList HANDLERS = new HandlerList();

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    /**
     * -- GETTER --
     * Get the player or CommandSender that executed the launch command
     *
     * @return the player or CommandSender that executed the launch command
     */
    @Getter
    private final CommandSender launcher;

    /**
     * -- GETTER --
     * Get the player who got launched into the air
     *
     * @return the player who got launched into the air
     */
    @Getter
    private final Player launched;

    /**
     * -- GETTER --
     * Get the height amount (y-value) that was added to the player velocity vector
     * Default: 1.5
     *
     * @return double height added to player velocity
     */
    @Getter
    private final double height;

    /**
     * -- GETTER --
     * Get the direction the player was flung in (forwards, backwards, left, right or random), relative to where they were facing
     *
     * @return the direction, or null if the player was launched straight up
     */
    @Getter
    private final String direction;

    /**
     * -- GETTER --
     * Get the vector that was added to the player velocity
     *
     * @return the velocity added to the player
     */
    @Getter
    private final Vector velocity;

    /***
     * This event is called after a player is launched into the air with this plugin's launch command, by adding a default (1.5) or other specified value to their velocity.
     * Only the y-value changes in the velocity.
     * @param launcher The player or CommandSender who executed the launch command
     * @param launched The player that got launched
     * @param height The height specified (default: 1.5)
     */
    public PlayerLaunchedEvent(CommandSender launcher, Player launched, double height) {
        this(launcher, launched, height, null, new Vector(0, height, 0));
    }

    /***
     * This event is called after a player is launched with this plugin's launch command.
     * @param launcher The player or CommandSender who executed the launch command
     * @param launched The player that got launched
     * @param height The strength specified (default: 1.5)
     * @param direction The direction the player was flung in, or null if launched straight up
     * @param velocity The vector that was added to the player velocity
     */
    public PlayerLaunchedEvent(CommandSender launcher, Player launched, double height, String direction, Vector velocity) {
        super(launched);
        this.launcher = launcher;
        this.launched = launched;
        this.height = height;
        this.direction = direction;
        this.velocity = velocity;
    }

}
