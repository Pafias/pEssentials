package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.pessentials.commands.modules.entity.EntityResolver;
import me.pafias.pessentials.commands.modules.entity.EntitySubcommand;
import me.pafias.pessentials.objects.User;
import me.pafias.putils.CC;
import me.pafias.putils.args.ArgumentException;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public abstract class TextDisplaySubcommand extends EntitySubcommand {

    private static final double LOOKUP_RANGE = 8;
    // How far from where you're looking a display can be and still be picked, as displays have no hitbox to aim at
    private static final double LOOKUP_TOLERANCE = 1.5;
    private static final double SPAWN_DISTANCE = 2;
    private static final int PREVIEW_LENGTH = 24;

    protected TextDisplaySubcommand(String usage, String description, String... names) {
        super(usage, description, names);
    }

    // Resolves the display to act on, telling the player if there is none
    protected TextDisplay requireDisplay(Player player) {
        final TextDisplay display = resolveDisplay(player);
        if (display == null) {
            player.sendMessage(CC.t("&cNo text display found. Look at one, or select it with /textdisplay select."));
        }
        return display;
    }

    protected static TextDisplay resolveDisplay(Player player) {
        if (EntityResolver.getSelected(player) instanceof TextDisplay selected) {
            return selected;
        }
        return lookupDisplay(player);
    }

    /**
     * The display closest to where the player is looking.
     */
    protected static TextDisplay lookupDisplay(Player player) {
        final Location eye = player.getEyeLocation();
        final Vector origin = eye.toVector();
        final Vector direction = eye.getDirection();
        TextDisplay closest = null;
        double closestDistance = LOOKUP_TOLERANCE;
        for (Entity entity : player.getNearbyEntities(LOOKUP_RANGE, LOOKUP_RANGE, LOOKUP_RANGE)) {
            if (!(entity instanceof TextDisplay display)) continue;
            // Either the display itself or where its text shows up, which the translation can move away from it
            final Vector3f translation = display.getTransformation().getTranslation();
            final Vector position = display.getLocation().toVector();
            final double distance = Math.min(
                    distanceFromSightLine(origin, direction, position),
                    distanceFromSightLine(origin, direction, position.clone().add(new Vector(translation.x(), translation.y(), translation.z()))));
            if (distance < closestDistance) {
                closest = display;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private static double distanceFromSightLine(Vector origin, Vector direction, Vector point) {
        final Vector offset = point.clone().subtract(origin);
        final double along = offset.dot(direction);
        // Behind the player
        if (along < 0) return Double.MAX_VALUE;
        return offset.subtract(direction.clone().multiply(along)).length();
    }

    protected void select(Player player, Entity entity) {
        final User user = plugin.getSM().getUserManager().getUser(player);
        if (user != null) {
            user.selectedEntity = entity.getUniqueId();
        }
    }

    /**
     * A spot in front of the player, facing them.
     */
    protected static Location inFront(Player player) {
        final Location eye = player.getEyeLocation();
        final Location location = eye.clone().add(eye.getDirection().multiply(SPAWN_DISTANCE));
        location.setYaw(eye.getYaw() + 180);
        location.setPitch(0);
        return location;
    }

    protected static void transform(Display display, Vector3f translation, Quaternionf leftRotation, Vector3f scale) {
        final Transformation current = display.getTransformation();
        display.setTransformation(new Transformation(translation, leftRotation, scale, current.getRightRotation()));
        // Starts the interpolation over, so the change animates when an interpolation duration is set
        display.setInterpolationDelay(0);
    }

    protected void requireArgs(ParsedArgs parsed, int count, String label) {
        if (parsed.size() <= count) {
            throw new ArgumentException("Usage: /" + label + " " + getName() + " " + getUsage());
        }
    }

    protected static float number(String arg) {
        try {
            return Float.parseFloat(arg);
        } catch (NumberFormatException ex) {
            throw new ArgumentException("Invalid number: " + arg);
        }
    }

    protected static int wholeNumber(String arg, int min, int max) {
        final int value;
        try {
            value = Integer.parseInt(arg);
        } catch (NumberFormatException ex) {
            throw new ArgumentException("Invalid number: " + arg);
        }
        if (value < min || value > max) {
            throw new ArgumentException("Must be between " + min + " and " + max + ": " + arg);
        }
        return value;
    }

    protected static <E extends Enum<E>> E parseEnum(Class<E> type, String arg) {
        try {
            return Enum.valueOf(type, arg.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ArgumentException("Invalid option: " + arg + " (" + String.join(", ", enumNames(type)) + ")");
        }
    }

    protected static List<String> enumNames(Class<? extends Enum<?>> type) {
        return Arrays.stream(type.getEnumConstants()).map(value -> value.name().toLowerCase(Locale.ROOT)).toList();
    }

    /**
     * Suggests a display's current value while typing over it.
     */
    protected static List<String> current(String value, String arg) {
        return value.startsWith(arg) ? Collections.singletonList(value) : Collections.emptyList();
    }

    protected static String vector(Vector3f vector) {
        return format(vector.x()) + " " + format(vector.y()) + " " + format(vector.z());
    }

    // Angles read back from a rotation are a little off, so 90 would show as 89.98 with two decimals
    protected static String angles(Vector3f degrees) {
        return String.format("%.1f %.1f %.1f", degrees.x(), degrees.y(), degrees.z());
    }

    /**
     * The rotation as degrees around the x, y and z axes, the way the rotate subcommand takes it.
     */
    protected static Vector3f degrees(Quaternionf rotation) {
        final Vector3f radians = rotation.getEulerAnglesXYZ(new Vector3f());
        return new Vector3f((float) Math.toDegrees(radians.x()), (float) Math.toDegrees(radians.y()), (float) Math.toDegrees(radians.z()));
    }

    /**
     * The start of a display's text on one line, without colors.
     */
    protected static String textPreview(TextDisplay display) {
        final String text = display.getText() == null ? "" : ChatColor.stripColor(display.getText()).replace("\n", " | ");
        if (text.isBlank()) return "nothing";
        return text.length() > PREVIEW_LENGTH ? text.substring(0, PREVIEW_LENGTH) + "..." : text;
    }

    // Everything after the subcommand as colored text, null if there's nothing. A literal \n starts a new line
    protected static String joinText(String[] args) {
        if (args.length < 2) return null;
        return CC.t(String.join(" ", Arrays.copyOfRange(args, 1, args.length)).replace("\\n", "\n"));
    }

}
