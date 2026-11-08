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

public class ScaleSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('r', "relative", "Multiply the current scale instead"));

    public ScaleSubcommand() {
        super("<size> | <x> <y> <z> " + PARSER.usage(), "Resize the display, the same on every axis or per axis", "scale", "size");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 1, label);
        final Vector3f scale;
        if (parsed.size() >= 4) {
            scale = new Vector3f(number(parsed.arg(1)), number(parsed.arg(2)), number(parsed.arg(3)));
        } else {
            final float size = number(parsed.arg(1));
            scale = new Vector3f(size, size, size);
        }
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        final Transformation current = display.getTransformation();
        if (parsed.has("relative")) {
            scale.mul(current.getScale());
        }
        transform(display, current.getTranslation(), current.getLeftRotation(), scale);
        player.sendActionBar(CC.t("&6Display scale: &b" + vector(scale)));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> {
            final ItemDisplay display = resolveDisplay(player);
            if (display == null || index < 1 || index > 3) return Collections.emptyList();
            final Vector3f scale = display.getTransformation().getScale();
            return current(format(index == 1 ? scale.x() : index == 2 ? scale.y() : scale.z()), current);
        });
    }

}
