package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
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
            player.sendMessage(LCC.t("&cNo entities found nearby!"));
            return;
        }
        entity.remove();
        final User user = plugin.getSM().getUserManager().getUser(player);
        user.flyingEntity = false;
        user.movingEntity = false;
        Reflection.sendActionbar(player, LCC.t("&6Removed: &r" + entity));
    }

}
