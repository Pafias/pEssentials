package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgumentException;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

public class TextSubcommand extends TextDisplaySubcommand {

    public TextSubcommand() {
        super("<text>", "Change the text, & color codes work and \\n starts a new line", "text", "settext");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final String text = joinText(args);
        if (text == null) {
            throw new ArgumentException("Usage: /" + label + " " + getName() + " " + getUsage());
        }
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setText(text);
        player.sendActionBar(CC.t("&6Display text: &b" + textPreview(display)));
    }

}
