package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

public class SpawnSubcommand extends TextDisplaySubcommand {

    public SpawnSubcommand() {
        super("[text]", "Spawns a text display in front of you and selects it, \\n starts a new line", "spawn", "s");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final String text = joinText(args);
        final TextDisplay display = player.getWorld().spawn(inFront(player), TextDisplay.class);
        display.setText(text == null ? "Text" : text);
        select(player, display);
        player.sendActionBar(CC.t("&6Spawned and selected a display: &b" + textPreview(display)));
    }

}
