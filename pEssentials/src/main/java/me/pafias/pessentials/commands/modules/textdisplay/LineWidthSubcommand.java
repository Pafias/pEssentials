package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Collections;
import java.util.List;

public class LineWidthSubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public LineWidthSubcommand() {
        super("<pixels>", "How wide a line can get before it wraps, 200 by default", "linewidth", "width");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final int width = wholeNumber(parsed.arg(1), 1, Integer.MAX_VALUE);
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setLineWidth(width);
        player.sendActionBar(CC.t("&6Display line width: &b" + width));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        final TextDisplay display = args.length == 2 ? resolveDisplay(player) : null;
        return display == null ? Collections.emptyList() : current(String.valueOf(display.getLineWidth()), args[1]);
    }

}
