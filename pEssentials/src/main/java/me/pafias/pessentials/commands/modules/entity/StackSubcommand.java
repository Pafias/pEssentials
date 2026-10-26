package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StackSubcommand extends EntitySubcommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('d', "unstack", "Take the whole stack on you apart"));

    public StackSubcommand() {
        super(PARSER.usage(), "Stack an entity on top of you (or unstack -d)", "stack");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (PARSER.parse(args).has("unstack")) {
            if (player.getPassengers().isEmpty()) {
                player.sendMessage(CC.t("&cNothing is stacked on you."));
                return;
            }
            unstack(player);
            player.sendActionBar(CC.t("&6Unstacked."));
            return;
        }
        final Entity entity = EntityResolver.resolveOutsideStack(player, false);
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entity found."));
            return;
        }
        Entity top = player;
        while (!top.getPassengers().isEmpty()) {
            top = top.getPassengers().get(0);
        }
        if (!top.addPassenger(entity)) {
            player.sendMessage(CC.t("&cFailed to stack entity."));
            return;
        }
        player.sendActionBar(CC.t("&6Stacked: &b" + entity.getName()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

    private void unstack(Entity vehicle) {
        for (Entity passenger : new ArrayList<>(vehicle.getPassengers())) {
            vehicle.removePassenger(passenger);
            unstack(passenger);
        }
    }

}
