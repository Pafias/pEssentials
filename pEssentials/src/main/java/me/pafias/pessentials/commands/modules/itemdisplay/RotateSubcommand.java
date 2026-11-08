package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.List;

public class RotateSubcommand extends ItemDisplaySubcommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('r', "relative", "Add to the current rotation instead"));

    public RotateSubcommand() {
        super("<x> <y> <z> " + PARSER.usage(), "Rotate the item, in degrees around each axis", "rotate", "rot");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        requireArgs(parsed, 3, label);
        final Vector3f angles = new Vector3f(number(parsed.arg(1)), number(parsed.arg(2)), number(parsed.arg(3)));
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        final Transformation current = display.getTransformation();
        // Relative turns on top of the current rotation, as adding up angles breaks down at 90 degrees
        final Quaternionf rotation = (parsed.has("relative") ? new Quaternionf(current.getLeftRotation()) : new Quaternionf()).rotateXYZ(
                (float) Math.toRadians(angles.x()), (float) Math.toRadians(angles.y()), (float) Math.toRadians(angles.z()));
        transform(display, current.getTranslation(), rotation, current.getScale());
        player.sendActionBar(CC.t("&6Display rotation: &b" + angles(degrees(rotation))));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> {
            final ItemDisplay display = resolveDisplay(player);
            if (display == null || index < 1 || index > 3) return Collections.emptyList();
            final Vector3f angles = degrees(display.getTransformation().getLeftRotation());
            return current(String.format("%.1f", index == 1 ? angles.x() : index == 2 ? angles.y() : angles.z()), current);
        });
    }

}
