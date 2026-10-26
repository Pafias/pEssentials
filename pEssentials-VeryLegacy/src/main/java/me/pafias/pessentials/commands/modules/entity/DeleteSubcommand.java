package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class DeleteSubcommand extends EntitySubcommand {

    public DeleteSubcommand() {
        super("", "Deletes an entity", "delete", "d", "dv", "remove");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = resolveEntity(player, true);
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entities found nearby!"));
            return;
        }
        entity.remove();
        user(player).flyingEntity = false;
        user(player).movingEntity = false;
        Reflection.sendActionbar(player, CC.t("&6Removed: &r" + entity));
    }

}
