package me.pafias.pessentials.commands.modules.itemdisplay;

import me.pafias.putils.CC;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

public class CloneSubcommand extends ItemDisplaySubcommand {

    public CloneSubcommand() {
        super("", "Copy a display in front of you, and select the copy", "clone", "copy");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ItemDisplay display = requireDisplay(player);
        if (display == null) return;
        final Location location = inFront(player);
        location.setYaw(display.getLocation().getYaw());
        location.setPitch(display.getLocation().getPitch());
        ItemDisplay clone;
        try {
            clone = (ItemDisplay) display.copy(location);
        } catch (Throwable ex) {
            // Entity#copy isn't available on older servers, so copy everything a display has by hand
            clone = player.getWorld().spawn(location, ItemDisplay.class);
            clone.setItemStack(display.getItemStack());
            clone.setItemDisplayTransform(display.getItemDisplayTransform());
            clone.setTransformation(display.getTransformation());
            clone.setBillboard(display.getBillboard());
            clone.setBrightness(display.getBrightness());
            clone.setViewRange(display.getViewRange());
            clone.setShadowRadius(display.getShadowRadius());
            clone.setShadowStrength(display.getShadowStrength());
            clone.setDisplayWidth(display.getDisplayWidth());
            clone.setDisplayHeight(display.getDisplayHeight());
            clone.setGlowColorOverride(display.getGlowColorOverride());
            clone.setGlowing(display.isGlowing());
            clone.setInterpolationDuration(display.getInterpolationDuration());
            try {
                clone.setTeleportDuration(display.getTeleportDuration());
            } catch (NoSuchMethodError ignored) {
            }
        }
        select(player, clone);
        player.sendActionBar(CC.t("&6Cloned and selected the display of &b" + itemName(clone)));
    }

}
