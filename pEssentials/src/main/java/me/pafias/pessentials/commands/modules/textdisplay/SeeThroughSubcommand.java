package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Collections;
import java.util.List;

public class SeeThroughSubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public SeeThroughSubcommand() {
        super(PARSER.usage(), "Toggle showing the text through blocks", "seethrough", "xray");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setSeeThrough(CommonOptions.toggle(parsed, display.isSeeThrough()));
        player.sendActionBar(CC.t("&6Display see through: &r" + (display.isSeeThrough() ? "&aON" : "&cOFF")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

}
