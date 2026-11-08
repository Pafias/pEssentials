package me.pafias.pessentials.commands.modules.textdisplay;

import me.pafias.putils.CC;
import org.bukkit.Location;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;

public class CloneSubcommand extends TextDisplaySubcommand {

    public CloneSubcommand() {
        super("", "Copy a display in front of you, and select the copy", "clone", "copy");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final TextDisplay display = requireDisplay(player);
        if (display == null) return;
        final Location location = inFront(player);
        location.setYaw(display.getLocation().getYaw());
        location.setPitch(display.getLocation().getPitch());
        TextDisplay clone;
        try {
            clone = (TextDisplay) display.copy(location);
        } catch (Throwable ex) {
            // Entity#copy isn't available on older servers, so copy everything a display has by hand
            clone = player.getWorld().spawn(location, TextDisplay.class);
            clone.setText(display.getText());
            clone.setBackgroundColor(display.getBackgroundColor());
            clone.setDefaultBackground(display.isDefaultBackground());
            clone.setTextOpacity(display.getTextOpacity());
            clone.setAlignment(display.getAlignment());
            clone.setLineWidth(display.getLineWidth());
            clone.setShadowed(display.isShadowed());
            clone.setSeeThrough(display.isSeeThrough());
            clone.setTransformation(display.getTransformation());
            clone.setBillboard(display.getBillboard());
            clone.setBrightness(display.getBrightness());
            clone.setViewRange(display.getViewRange());
            clone.setShadowRadius(display.getShadowRadius());
            clone.setShadowStrength(display.getShadowStrength());
            clone.setDisplayWidth(display.getDisplayWidth());
            clone.setDisplayHeight(display.getDisplayHeight());
            clone.setInterpolationDuration(display.getInterpolationDuration());
            try {
                clone.setTeleportDuration(display.getTeleportDuration());
            } catch (NoSuchMethodError ignored) {
            }
        }
        select(player, clone);
        player.sendActionBar(CC.t("&6Cloned and selected the display: &b" + textPreview(clone)));
    }

}
