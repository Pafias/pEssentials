package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TeleportCommand extends ICommand {

    public TeleportCommand() {
        super("teleport", "essentials.teleport", "Teleportation", "/tp <player> [player] | [player] <x> <y> <z> [world]", "tp");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0)
            sender.sendMessage(CC.t("&c/" + label + " <player> [player] &7or &c/" + label + " [player] <x> <y> <z> [world]"));
        else if (args.length == 1) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players!"));
                return;
            }
            final User player = plugin.getSM().getUserManager().getUser((Player) sender);
            final User target = plugin.getSM().getUserManager().getUser(args[0]);
            if (target == null || !player.getPlayer().canSee(target.getPlayer())) {
                sender.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
            player.getPlayer().teleport(target.getPlayer());
            sender.sendMessage(CC.t("&6Teleported to &d" + target.getName()));
        } else if (args.length == 2) {
            final User player1 = plugin.getSM().getUserManager().getUser(args[0]);
            final User player2 = plugin.getSM().getUserManager().getUser(args[1]);
            if (player1 == null || player2 == null || !RandomUtils.canSee(sender, player1.getPlayer()) || !RandomUtils.canSee(sender, player2.getPlayer())) {
                sender.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
            if (player1.getPlayer() != sender && !canMoveOthers(sender)) {
                sender.sendMessage(CC.t("&cYou do not have permission to teleport other players!"));
                return;
            }
            player1.getPlayer().teleport(player2.getPlayer());
            sender.sendMessage(CC.t("&6Teleported &d" + player1.getName() + " &6to &d" + player2.getName()));
        } else if (args.length <= 5) {
            // x y z [world] teleports yourself, <player> x y z [world] teleports someone else
            final boolean self = args.length == 3 || (args.length == 4 && !isCoordinate(args[3]));
            final Player target;
            if (self) {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(CC.t("&cOnly players!"));
                    return;
                }
                target = (Player) sender;
            } else {
                target = plugin.getServer().getPlayer(args[0]);
                if (target == null || !RandomUtils.canSee(sender, target)) {
                    sender.sendMessage(CC.t("&cPlayer not found!"));
                    return;
                }
            }
            if (target != sender && !canMoveOthers(sender)) {
                sender.sendMessage(CC.t("&cYou do not have permission to teleport other players!"));
                return;
            }
            final int offset = self ? 0 : 1;
            final Location from = target.getLocation();
            World world = from.getWorld();
            if (args.length > offset + 3) {
                world = plugin.getServer().getWorld(args[offset + 3]);
                if (world == null) {
                    sender.sendMessage(CC.t("&cWorld not found!"));
                    return;
                }
            }
            final double x, y, z;
            try {
                x = coordinate(args[offset], from.getX());
                y = coordinate(args[offset + 1], from.getY());
                z = coordinate(args[offset + 2], from.getZ());
            } catch (NumberFormatException ex) {
                sender.sendMessage(CC.t("&cInvalid coordinates."));
                return;
            }
            target.teleport(new Location(world, x, y, z, from.getYaw(), from.getPitch()));
            final String where = String.format("%.2f, %.2f, %.2f &6in &d%s", x, y, z, world.getName());
            if (target == sender)
                sender.sendMessage(CC.t("&6Teleported to &d" + where));
            else
                sender.sendMessage(CC.t("&6Teleported &d" + target.getName() + " &6to &d" + where));
        } else
            sender.sendMessage(CC.t("&c/" + label + " <player> [player] &7or &c/" + label + " [player] <x> <y> <z> [world]"));
    }

    /**
     * Moving someone other than yourself is what /tphere does, so it needs the same permission.
     */
    private static boolean canMoveOthers(CommandSender sender) {
        return sender.hasPermission("essentials.tphere");
    }

    private static boolean isCoordinate(String arg) {
        try {
            coordinate(arg, 0);
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /**
     * A plain number, or ~ / ~5 relative to the current value.
     */
    private static double coordinate(String arg, double current) {
        if (arg.startsWith("~"))
            return current + (arg.length() == 1 ? 0 : Double.parseDouble(arg.substring(1)));
        return Double.parseDouble(arg);
    }

    private List<String> worlds(String current) {
        final List<String> names = new ArrayList<>();
        for (World world : plugin.getServer().getWorlds())
            if (world.getName().toLowerCase().startsWith(current.toLowerCase()))
                names.add(world.getName());
        return names;
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            final List<String> list = new ArrayList<>(RandomUtils.tabCompletePlayers(sender, args[0]));
            if (args[0].isEmpty())
                list.add("~");
            return list;
        }
        final boolean self = isCoordinate(args[0]);
        final int index = self ? args.length - 1 : args.length - 2;
        if (!self && args.length == 2) {
            final List<String> list = new ArrayList<>(RandomUtils.tabCompletePlayers(sender, args[1]));
            if (args[1].isEmpty())
                list.add("~");
            return list;
        }
        if (index < 3)
            return args[args.length - 1].isEmpty() ? Collections.singletonList("~") : Collections.<String>emptyList();
        if (index == 3)
            return worlds(args[args.length - 1]);
        return Collections.emptyList();
    }

}
