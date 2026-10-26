package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.Location;
import org.bukkit.entity.*;

import java.util.*;

public class KillallSubcommand extends EntitySubcommand {

    private static final int KILLALL_DEFAULT_RADIUS = 20;
    private static final int KILLALL_MAX_RADIUS = 100;

    public KillallSubcommand() {
        super("<type|all> [-r <radius>] [-n]", "Remove all entities of a type nearby (-n only counts them)", "killall", "butcher");
    }

    @Override
    public void execute(Player player, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs, "r", "radius");
        final String[] args = flags.args();
        if (args.length < 2) {
            player.sendMessage(CC.t("&c/" + label + " " + args[0] + " <type|all> [-r <radius>] [-n]"));
            return;
        }
        final boolean all = args[1].equalsIgnoreCase("all");
        final EntityType type = all ? null : parseType(args[1]);
        if (!all && (type == null || type == EntityType.PLAYER)) {
            player.sendMessage(CC.t("&cInvalid entity!"));
            return;
        }
        final int radius;
        try {
            radius = Integer.parseInt(flags.value("r", "radius", String.valueOf(KILLALL_DEFAULT_RADIUS)));
        } catch (NumberFormatException ex) {
            player.sendMessage(CC.t("&cInvalid radius."));
            return;
        }
        if (radius < 1 || radius > KILLALL_MAX_RADIUS) {
            player.sendMessage(CC.t("&cRadius must be between 1 and " + KILLALL_MAX_RADIUS + "."));
            return;
        }
        final boolean dryRun = flags.has("n", "dry-run");
        final Location location = player.getLocation();
        final double radiusSquared = (double) radius * radius;
        int count = 0;
        for (Entity nearby : player.getNearbyEntities(radius, radius, radius)) {
            if (nearby instanceof Player) continue;
            // There's no Mob type on this version, so "all" means anything alive
            if (all ? !(nearby instanceof LivingEntity) : nearby.getType() != type) continue;
            if (nearby.getLocation().distanceSquared(location) > radiusSquared) continue;
            if (!dryRun) nearby.remove();
            count++;
        }
        final String what = all ? "mobs" : type.name().toLowerCase(Locale.ROOT);
        Reflection.sendActionbar(player, CC.t((dryRun ? "&6Found &b" : "&6Removed &b") + count + " &6" + what + " within " + radius + " blocks."
                + (dryRun ? " &7(dry run, nothing removed)" : "")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        if (args.length != 2) return Collections.emptyList();
        final List<String> list = new ArrayList<>();
        if ("all".startsWith(args[1].toLowerCase(Locale.ROOT)))
            list.add("all");
        list.addAll(entityTypes(args[1]));
        return list;
    }

}
