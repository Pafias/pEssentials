package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class DeleteSubcommand extends EntitySubcommand {

    public DeleteSubcommand() {
        super("", "Deletes an entity", "delete", "d", "dv", "remove");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = EntityResolver.resolveEntity(player, true);
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entities found nearby!"));
            return;
        }
        entity.remove();
        player.sendActionBar(CC.t("&6Removed: &r" + entity));
    }

}
