package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class StackSubcommand extends EntitySubcommand {

    public StackSubcommand() {
        super("[-d]", "Stack an entity on top of you (or unstack -d)", "stack");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (Flags.parse(args).has("d", "unstack")) {
            if (player.getPassenger() == null) {
                player.sendMessage(CC.t("&cNothing is stacked on you."));
                return;
            }
            unstack(player);
            Reflection.sendActionbar(player, CC.t("&6Unstacked."));
            return;
        }
        final Entity selected = getSelected(player);
        final Entity entity = selected != null && !isInStack(player, selected) ? selected : closest(player, false, null);
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entity found."));
            return;
        }
        Entity top = player;
        while (top.getPassenger() != null)
            top = top.getPassenger();
        if (!top.setPassenger(entity)) {
            player.sendMessage(CC.t("&cFailed to stack entity."));
            return;
        }
        Reflection.sendActionbar(player, CC.t("&6Stacked: &b" + entity.getType().name().toLowerCase(Locale.ROOT)));
    }

    private void unstack(Entity vehicle) {
        final Entity passenger = vehicle.getPassenger();
        if (passenger == null) return;
        vehicle.eject();
        unstack(passenger);
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(Collections.singletonList("-d"), args[1]) : Collections.<String>emptyList();
    }

}
