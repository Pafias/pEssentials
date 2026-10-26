package me.pafias.pessentials.util;

import me.pafias.pessentials.pEssentials;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RandomUtils {

    private static final pEssentials plugin = pEssentials.get();

    public static Set<Player> getStaffOnline(String perm) {
        Set<Player> staff = new HashSet<>();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.hasPermission(perm))
                staff.add(p);
        }
        return staff;
    }

    /**
     * Whether the whole server is shutting down, as opposed to only plugins being reloaded.
     * Old servers have no API for it, so they're asked through their internals.
     */
    public static boolean isServerStopping() {
        final Server server = plugin.getServer();
        try {
            final Object minecraftServer = server.getClass().getMethod("getServer").invoke(server);
            return !(Boolean) minecraftServer.getClass().getMethod("isRunning").invoke(minecraftServer);
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Whether the sender may see this player, so vanished players can't be found through commands. Console sees everyone.
     */
    public static boolean canSee(CommandSender sender, Player target) {
        return !(sender instanceof Player) || ((Player) sender).canSee(target);
    }

    /**
     * Online players whose name starts with the input, leaving out the ones the sender can't see.
     */
    public static List<String> tabCompletePlayers(CommandSender sender, String input) {
        final List<String> names = new ArrayList<>();
        final String prefix = input.toLowerCase();
        for (Player p : plugin.getServer().getOnlinePlayers())
            if (canSee(sender, p) && p.getName().toLowerCase().startsWith(prefix))
                names.add(p.getName());
        return names;
    }

    public static boolean containsIgnoreCase(String[] array, String search) {
        for (String arg : array) {
            if (arg != null && arg.toLowerCase().contains(search.toLowerCase()))
                return true;
        }
        return false;
    }

    // Helper method for Java 7 compatibility
    public static String join(String[] array, String delimiter) {
        if (array == null || array.length == 0)
            return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) {
                sb.append(delimiter);
            }
        }
        return sb.toString();
    }

}
