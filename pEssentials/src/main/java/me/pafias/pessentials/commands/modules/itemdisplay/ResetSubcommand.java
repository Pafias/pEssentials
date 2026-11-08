package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ResetSubcommand extends ItemDisplaySubcommand {

    public ResetSubcommand() {
        super("", "Undo all scaling, rotating and offsetting", "reset");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        transform(display, new Vector3f(), new Quaternionf(), new Vector3f(1, 1, 1));
        player.sendActionBar(CC.t("&6Display transformation reset."));
    }

}
