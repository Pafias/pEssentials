package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.List;

public class TranslateSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('r', "relative", "Add to the current offset instead"));

    public TranslateSubcommand() {
        super("<x> <y> <z> " + PARSER.usage(), "Offset the item from the display's position, without moving the display", "translate", "offset");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 3, label);
        final Vector3f translation = new Vector3f(number(parsed.arg(1)), number(parsed.arg(2)), number(parsed.arg(3)));
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        final Transformation current = display.getTransformation();
        if (parsed.has("relative")) {
            translation.add(current.getTranslation());
        }
        transform(display, translation, current.getLeftRotation(), current.getScale());
        player.sendActionBar(CC.t("&6Display offset: &b" + vector(translation)));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> {
            final ItemDisplay display = resolveDisplay(player);
            if (display == null || index < 1 || index > 3) return Collections.emptyList();
            final Vector3f translation = display.getTransformation().getTranslation();
            return current(format(index == 1 ? translation.x() : index == 2 ? translation.y() : translation.z()), current);
        });
    }

}
