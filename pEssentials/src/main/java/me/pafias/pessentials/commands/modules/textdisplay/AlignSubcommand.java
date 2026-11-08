package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Collections;
import java.util.List;

public class AlignSubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public AlignSubcommand() {
        super("<left|center|right>", "Which side the lines line up on", "align", "alignment");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final TextDisplay.TextAlignment alignment = parseEnum(TextDisplay.TextAlignment.class, parsed.arg(1));
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setAlignment(alignment);
        player.sendActionBar(CC.t("&6Display alignment: &b" + alignment.name().toLowerCase()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(enumNames(TextDisplay.TextAlignment.class), args[1]) : Collections.emptyList();
    }

}
