package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class TransformSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser();

    public TransformSubcommand() {
        super("<mode>", "How the item is held, like on a head, in a hand or in an item frame (fixed)", "transform", "mode");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final ItemDisplay.ItemDisplayTransform transform = parseEnum(ItemDisplay.ItemDisplayTransform.class, parsed.arg(1));
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        display.setItemDisplayTransform(transform);
        player.sendActionBar(CC.t("&6Display transform: &b" + transform.name().toLowerCase()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(enumNames(ItemDisplay.ItemDisplayTransform.class), args[1]) : Collections.emptyList();
    }

}
