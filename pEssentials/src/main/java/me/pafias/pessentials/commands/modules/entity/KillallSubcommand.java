package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class KillallSubcommand extends EntitySubcommand {

    private static final int KILLALL_DEFAULT_RADIUS = 16;
    private static final int KILLALL_MAX_RADIUS = 128;

    private static final ArgParser PARSER = new ArgParser(
            Option.value('r', "radius", "blocks", "How far to look (default " + KILLALL_DEFAULT_RADIUS + ")"),
            Option.flag('n', "dry-run", "Only count them, don't remove anything")
    );

    public KillallSubcommand() {
        super("<type|all> " + PARSER.usage(), "Remove nearby entities of a type (all = mobs)", "killall");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        if (parsed.size() < 2) {
            player.sendMessage(CC.t("&c/" + label + " killall <type|all> " + PARSER.usage()));
            return;
        }
        final boolean all = parsed.arg(1).equalsIgnoreCase("all");
        final EntityType type = all ? null : EntityType.fromName(parsed.arg(1));
        if (!all && (type == null || type == EntityType.PLAYER)) {
            player.sendMessage(CC.t("&cInvalid entity!"));
            return;
        }
        final int radius = parsed.getInt("radius", KILLALL_DEFAULT_RADIUS);
        if (radius < 1 || radius > KILLALL_MAX_RADIUS) {
            player.sendMessage(CC.t("&cRadius must be between 1 and " + KILLALL_MAX_RADIUS + "."));
            return;
        }
        final boolean dryRun = parsed.has("dry-run");
        final Location location = player.getLocation();
        final double radiusSquared = (double) radius * radius;
        int count = 0;
        for (Entity nearby : player.getNearbyEntities(radius, radius, radius)) {
            if (nearby instanceof Player) continue;
            if (all ? !(nearby instanceof Mob) : nearby.getType() != type) continue;
            if (nearby.getLocation().distanceSquared(location) > radiusSquared) continue;
            if (!dryRun) nearby.remove();
            count++;
        }
        final String what = all ? "mobs" : type.name().toLowerCase();
        player.sendActionBar(CC.t((dryRun ? "&6Found &b" : "&6Removed &b") + count + " &6" + what + " within " + radius + " blocks."
                + (dryRun ? " &7(dry run, nothing removed)" : "")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> {
            if (index != 1) return Collections.emptyList();
            final List<String> list = new ArrayList<>();
            if ("all".startsWith(current.toLowerCase())) {
                list.add("all");
            }
            list.addAll(entityTypes(current));
            return list;
        });
    }

}
