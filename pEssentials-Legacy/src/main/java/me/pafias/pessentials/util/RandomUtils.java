package me.pafias.pessentials.util;

import me.pafias.pessentials.pEssentials;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class RandomUtils {

    private static final pEssentials plugin = pEssentials.get();

    public static Collection<Player> getStaffOnline(String perm) {
        final Collection<Player> staffOnline = new ArrayList<>();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.hasPermission(perm))
                staffOnline.add(p);
        }
        return staffOnline;
    }

    /**
     * Whether the whole server is shutting down, as opposed to only plugins being reloaded.
     * Only newer Paper has an API for it, older servers are asked through their internals.
     */
    public static boolean isServerStopping() {
        final Server server = plugin.getServer();
        try {
            return (Boolean) server.getClass().getMethod("isStopping").invoke(server);
        } catch (Throwable ignored) {
        }
        try {
            final Object minecraftServer = server.getClass().getMethod("getServer").invoke(server);
            return !(Boolean) minecraftServer.getClass().getMethod("isRunning").invoke(minecraftServer);
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean containsIgnoreCase(Collection<String> collection, String s) {
        for (String ss : collection)
            if (s.equalsIgnoreCase(ss)) return true;
        return false;
    }

    public static List<String> tabCompletePlayers(CommandSender sender, String input) {
        final String prefix = input.toLowerCase();
        final Player senderPlayer = sender instanceof Player ? (Player) sender : null;
        final List<String> result = new ArrayList<>(plugin.getServer().getOnlinePlayers().size());
        for (final Player player : plugin.getServer().getOnlinePlayers()) {
            if (senderPlayer == null || senderPlayer.canSee(player)) {
                if (player.getName().regionMatches(true, 0, prefix, 0, prefix.length())) {
                    result.add(player.getName());
                }
            }
        }
        return result;
    }

}
