package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Collections;
import java.util.List;

public class OpacitySubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public OpacitySubcommand() {
        super("<0-255>", "How solid the text is, 255 is fully solid", "opacity", "alpha");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final int opacity = wholeNumber(parsed.arg(1), 0, 255);
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setTextOpacity((byte) opacity);
        player.sendActionBar(CC.t("&6Display text opacity: &b" + opacity));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        final TextDisplay display = args.length == 2 ? resolveDisplay(player) : null;
        return display == null ? Collections.emptyList() : current(String.valueOf(display.getTextOpacity() & 0xFF), args[1]);
    }

}
