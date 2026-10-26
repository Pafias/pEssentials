package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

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
                sender.sendMessage(CC.t("&cYou do not have permission to repair other people's items."));
                return;
            }
            target = plugin.getServer().getPlayer(args[playerIndex]);
            if (target == null || (sender instanceof Player senderPlayer && !senderPlayer.canSee(target))) {
                sender.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else if (sender instanceof Player player)
            target = player;
        else {
            sender.sendMessage(CC.tf("&c/%s [all] <player>", label));
            return;
        }

        final String whose = target == sender ? "" : " &6for &d" + target.getName();
        if (all) {
            int repaired = 0;
            // Includes armor and the offhand
            final ItemStack[] contents = target.getInventory().getContents();
            for (ItemStack item : contents)
                if (repair(item))
                    repaired++;
            target.getInventory().setContents(contents);
            if (repaired == 0)
                sender.sendMessage(CC.t("&cThere was nothing to repair."));
            else
                sender.sendMessage(CC.tf("&6Repaired &d%d &6item%s%s", repaired, repaired == 1 ? "" : "s", whose));
        } else {
            final ItemStack item = target.getInventory().getItemInMainHand();
            if (repair(item)) {
                target.getInventory().setItemInMainHand(item);
                sender.sendMessage(CC.t("&6Repaired &d" + item.getType().getKey().getKey() + whose));
            } else
                sender.sendMessage(CC.t("&cThat item can't be repaired."));
        }
    }

    /**
     * @return whether the item was damaged and has been repaired
     */
    private boolean repair(ItemStack item) {
        if (item == null || item.getType().isAir() || !(item.getItemMeta() instanceof Damageable meta) || meta.getDamage() <= 0)
            return false;
        meta.setDamage(0);
        item.setItemMeta(meta);
        return true;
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
