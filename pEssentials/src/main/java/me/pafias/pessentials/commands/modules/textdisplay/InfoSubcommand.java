package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;

public class InfoSubcommand extends TextDisplaySubcommand {

    public InfoSubcommand() {
        super("", "Show everything about a display", "info", "i");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        final Location location = display.getLocation();
        final Transformation transformation = display.getTransformation();
        final Display.Brightness brightness = display.getBrightness();
        player.sendMessage(CC.t("&6Text display: &b" + textPreview(display)
                + " &6billboard: &b" + display.getBillboard().name().toLowerCase()));
        player.sendMessage(CC.t("&6Align: &b" + display.getAlignment().name().toLowerCase()
                + " &6line width: &b" + display.getLineWidth()
                + " &6opacity: &b" + (display.getTextOpacity() & 0xFF)
                + " &6background: &b" + BackgroundSubcommand.describe(display)
                + " &6text shadow: " + bool(display.isShadowed())
                + " &6see through: " + bool(display.isSeeThrough())));
        player.sendMessage(CC.t(String.format("&6Location: &7%s %.2f %.2f %.2f &6facing: &7%.1f %.1f",
                location.getWorld().getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch())));
        player.sendMessage(CC.t("&6Scale: &b" + vector(transformation.getScale())
                + " &6rotation: &b" + angles(degrees(transformation.getLeftRotation()))
                + " &6offset: &b" + vector(transformation.getTranslation())));
        player.sendMessage(CC.t("&6Brightness: &b" + (brightness == null ? "surroundings" : brightness.getBlockLight() + "&7/&b" + brightness.getSkyLight())
                + " &6view range: &b" + format(display.getViewRange())
                + " &6shadow: &b" + format(display.getShadowRadius()) + "&7/&b" + format(display.getShadowStrength())
                + " &6culling: &b" + format(display.getDisplayWidth()) + "&7x&b" + format(display.getDisplayHeight())));
        String teleportDuration;
        try {
            teleportDuration = String.valueOf(display.getTeleportDuration());
        } catch (NoSuchMethodError ex) {
            teleportDuration = "unsupported";
        }
        player.sendMessage(CC.t("&6Interpolation: &b" + display.getInterpolationDuration()
                + " &6teleport duration: &b" + teleportDuration));
    }

}
