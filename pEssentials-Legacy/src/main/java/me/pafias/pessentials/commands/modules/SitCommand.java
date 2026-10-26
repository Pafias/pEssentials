package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class SitCommand extends ICommand {

    public static Map<HumanEntity, ArmorStand> map = new WeakHashMap<>();

    public SitCommand() {
        super("sit", "essentials.sit", "Sit down", "/sit [player]", "chair");
    }

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            toggle(player);
        } else {
            if (!sender.hasPermission(getPermission() + ".others")) {
                sender.sendMessage(LCC.t("&cYou do not have permission to make other players sit!"));
                return;
            }
            final Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                sender.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
            toggle(target);
        }
    }

    /**
     * Toggles sitting for the given player.
     *
     * @return true if the player is now sitting, false if they stood up
     */
    private boolean toggle(Player player) {
        final ArmorStand existing = map.remove(player);
        if (existing != null) {
            existing.remove();
            return false;
        }
        if (player.isInsideVehicle())
            player.leaveVehicle();
        final Location location = player.getLocation().clone();
        try {
            location.subtract(0, player.getHeight(), 0);
        } catch (Throwable t) {
            location.subtract(0, 1, 0);
        }
        location.add(0, 0.1, 0);
        final ArmorStand as = player.getWorld().spawn(location, ArmorStand.class);
        as.setGravity(false);
        as.setVisible(false);
        as.setPassenger(player);
        map.put(player, as);
        return true;
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && sender.hasPermission(getPermission() + ".others"))
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        else return Collections.emptyList();
    }

}
