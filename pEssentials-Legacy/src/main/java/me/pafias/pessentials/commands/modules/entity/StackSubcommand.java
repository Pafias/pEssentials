package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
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
            if (passengers(player).isEmpty()) {
                player.sendMessage(LCC.t("&cNothing is stacked on you."));
                return;
            }
            unstack(player);
            Reflection.sendActionbar(player, LCC.t("&6Unstacked."));
            return;
        }
        final Entity entity = EntityResolver.resolveOutsideStack(player, false);
        if (entity == null) {
            player.sendMessage(LCC.t("&cNo entity found."));
            return;
        }
        Entity top = player;
        while (!passengers(top).isEmpty()) {
            top = passengers(top).get(0);
        }
        mount(top, entity);
        if (!passengers(top).contains(entity)) {
            player.sendMessage(LCC.t("&cFailed to stack entity."));
            return;
        }
        Reflection.sendActionbar(player, LCC.t("&6Stacked: &b" + entity.getName()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

    private void unstack(Entity vehicle) {
        final List<Entity> riding = new ArrayList<>(passengers(vehicle));
        vehicle.eject();
        for (Entity passenger : riding) {
            unstack(passenger);
        }
    }

}
