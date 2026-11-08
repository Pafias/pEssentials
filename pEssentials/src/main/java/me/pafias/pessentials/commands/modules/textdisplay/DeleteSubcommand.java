package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;

public class DeleteSubcommand extends TextDisplaySubcommand {

    public DeleteSubcommand() {
        super("", "Delete a display", "delete", "remove");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.remove();
        player.sendActionBar(CC.t("&6Deleted the display: &b" + textPreview(display)));
    }

}
