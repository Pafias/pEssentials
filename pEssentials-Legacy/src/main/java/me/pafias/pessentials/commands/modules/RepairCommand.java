package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RepairCommand extends ICommand {

    public RepairCommand() {
        super("repair", "essentials.repair", "Repair the item in your hand, or your whole inventory", "/repair [all] [player]", "fix");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        final boolean all = args.length > 0 && args[0].equalsIgnoreCase("all");
        final int playerIndex = all ? 1 : 0;
        final Player target;
        if (args.length > playerIndex) {
            if (!sender.hasPermission(getPermission() + ".others")) {
                sender.sendMessage(LCC.t("&cYou do not have permission to repair other people's items."));
                return;
            }
            target = plugin.getServer().getPlayer(args[playerIndex]);
            if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                sender.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
        } else if (sender instanceof Player)
            target = (Player) sender;
        else {
            sender.sendMessage(LCC.tf("&c/%s [all] <player>", label));
            return;
        }

        final String whose = target == sender ? "" : " &6for &d" + target.getName();
        if (all) {
            int repaired = 0;
            // Includes armor, and the offhand on 1.9+
            final ItemStack[] contents = target.getInventory().getContents();
            for (ItemStack item : contents)
                if (repair(item))
                    repaired++;
            target.getInventory().setContents(contents);
            if (plugin.parseVersion() < 9) {
                // Armor isn't part of the contents before 1.9
                final ItemStack[] armor = target.getInventory().getArmorContents();
                for (ItemStack item : armor)
                    if (repair(item))
                        repaired++;
                target.getInventory().setArmorContents(armor);
            }
            if (repaired == 0)
                sender.sendMessage(LCC.t("&cThere was nothing to repair."));
            else
                sender.sendMessage(LCC.tf("&6Repaired &d%d &6item%s%s", repaired, repaired == 1 ? "" : "s", LCC.t(whose)));
        } else {
            final ItemStack item = itemInHand(target);
            if (repair(item)) {
                setItemInHand(target, item);
                sender.sendMessage(LCC.t("&6Repaired &d" + item.getType().name().toLowerCase() + whose));
            } else
                sender.sendMessage(LCC.t("&cThat item can't be repaired."));
        }
    }

    /**
     * @return whether the item was damaged and has been repaired
     */
    @SuppressWarnings("deprecation")
    private boolean repair(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || item.getType().getMaxDurability() <= 0)
            return false;
        if (plugin.parseVersion() < 13) {
            // Damage was the item's data value before 1.13
            if (item.getDurability() <= 0) return false;
            item.setDurability((short) 0);
            return true;
        }
        final ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable) || ((Damageable) meta).getDamage() <= 0)
            return false;
        ((Damageable) meta).setDamage(0);
        item.setItemMeta(meta);
        return true;
    }

    // Main hand is 1.9+
    @SuppressWarnings("deprecation")
    private static ItemStack itemInHand(Player player) {
        try {
            return player.getInventory().getItemInMainHand();
        } catch (LinkageError ex) {
            return player.getItemInHand();
        }
    }

    @SuppressWarnings("deprecation")
    private static void setItemInHand(Player player, ItemStack item) {
        try {
            player.getInventory().setItemInMainHand(item);
        } catch (LinkageError ex) {
            player.setItemInHand(item);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        final boolean others = sender.hasPermission(getPermission() + ".others");
        if (args.length == 1) {
            final List<String> list = new ArrayList<>();
            if ("all".startsWith(args[0].toLowerCase()))
                list.add("all");
            if (others)
                list.addAll(RandomUtils.tabCompletePlayers(sender, args[0]));
            return list;
        } else if (args.length == 2 && others && args[0].equalsIgnoreCase("all"))
            return RandomUtils.tabCompletePlayers(sender, args[1]);
        return Collections.emptyList();
    }

}
