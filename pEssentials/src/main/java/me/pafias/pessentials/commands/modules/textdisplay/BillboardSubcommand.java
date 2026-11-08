package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class BillboardSubcommand extends TextDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public BillboardSubcommand() {
        super("<fixed|vertical|horizontal|center>", "Make the display turn to face whoever is looking at it", "billboard", "bb");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final Display.Billboard billboard = parseEnum(Display.Billboard.class, parsed.arg(1));
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setBillboard(billboard);
        player.sendActionBar(CC.t("&6Display billboard: &b" + billboard.name().toLowerCase()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(enumNames(Display.Billboard.class), args[1]) : Collections.emptyList();
    }

}
