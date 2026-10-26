package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class RideSubcommand extends EntitySubcommand {

    private static final ArgParser PARSER = new ArgParser(
            Option.flag('d', "dismount", "Get off what you are riding"),
            Option.flag('p', "no-players", "Don't pick players to ride")
    );

    public RideSubcommand() {
        super(PARSER.usage(), "Ride on (or dismount -d) an entity (-p excludes players)", "ride", "r");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        if (parsed.has("dismount")) {
            if (!player.isInsideVehicle()) {
                player.sendMessage(LCC.t("&cYou are not riding anything."));
                return;
            }
            player.leaveVehicle();
            return;
        }
        final Entity entity = EntityResolver.resolveOutsideStack(player, parsed.has("no-players"));
        if (entity == null) {
            player.sendMessage(LCC.t("&cNo entity found."));
            return;
        }
        mount(entity, player);
        Reflection.sendActionbar(player, LCC.t("&6Now riding: &b" + entity));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

}
