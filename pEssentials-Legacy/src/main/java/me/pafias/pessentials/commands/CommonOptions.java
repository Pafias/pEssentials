package me.pafias.pessentials.commands;

import me.pafias.putils.args.ArgumentException;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Bukkit;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Options that several commands share, so they look and behave the same everywhere.
 */
public final class CommonOptions {

    private CommonOptions() {
    }

    public static Option silent() {
        return Option.flag('s', "silent", "Don't notify the target");
    }

    public static Option on() {
        return Option.flag("on", "Turn it on instead of toggling");
    }

    public static Option off() {
        return Option.flag("off", "Turn it off instead of toggling");
    }

    public static Option world() {
        return Option.value('w', "world", "world", "The world to change")
                .completes((sender, current) -> worlds(current));
    }

    /**
     * The new state for a toggle: forced by --on or --off, otherwise the opposite of the current state.
     */
    public static boolean toggle(ParsedArgs parsed, boolean current) {
        final boolean on = parsed.has("on");
        final boolean off = parsed.has("off");
        if (on && off)
            throw new ArgumentException("Use either --on or --off, not both.");
        return on || (!off && !current);
    }

    public static List<String> worlds(String current) {
        final String lower = current.toLowerCase();
        return Bukkit.getWorlds().stream()
                // Not World::getName, that compiles to WorldInfo#getName which only exists on 1.17+
                .map(world -> world.getName())
                .filter(name -> name.toLowerCase().startsWith(lower))
                .collect(Collectors.toList());
    }

}
