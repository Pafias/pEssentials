package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ItemCommand extends ICommand {

    // Same limit as vanilla /give
    private static final int MAX_STACKS = 100;

    public ItemCommand() {
        super("item", "essentials.item", "Get an item", "/item <item[:data]> [amount] [player]", "i", "giveitem");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(CC.tf("&c/%s <item[:data]> [amount] [player]", label));
            return;
        }

        final ItemStack item = parseItem(args[0]);
        if (item == null) {
            sender.sendMessage(CC.t("&cUnknown item: &e" + args[0]));
            return;
        }

        int amount = 1;
        if (args.length > 1) {
            try {
                amount = Integer.parseInt(args[1]);
            } catch (NumberFormatException ex) {
                sender.sendMessage(CC.t("&cInvalid amount: &e" + args[1]));
                return;
            }
            final int max = item.getMaxStackSize() * MAX_STACKS;
            if (amount < 1 || amount > max) {
                sender.sendMessage(CC.tf("&cAmount must be between 1 and %d.", max));
                return;
            }
        }

        final Player target;
        if (args.length > 2) {
            if (!sender.hasPermission(getPermission() + ".others")) {
                sender.sendMessage(CC.t("&cYou do not have permission to give items to others."));
                return;
            }
            target = plugin.getServer().getPlayer(args[2]);
            if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                sender.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else if (sender instanceof Player)
            target = (Player) sender;
        else {
            sender.sendMessage(CC.tf("&c/%s <item[:data]> <amount> <player>", label));
            return;
        }

        give(target, item, amount);
        final String name = item.getType().name().toLowerCase(Locale.ROOT);
        if (target == sender)
            sender.sendMessage(CC.tf("&6Gave you &d%dx %s", amount, name));
        else
            sender.sendMessage(CC.tf("&6Gave &d%s %dx %s", target.getName(), amount, name));
    }

    /**
     * Accepts plain names (diamond, minecraft:diamond) and a data value (wool:14 for red wool),
     * as colors and variants are data values on these versions.
     */
    @SuppressWarnings("deprecation")
    private ItemStack parseItem(String input) {
        String name = input;
        short data = 0;
        final int colon = input.lastIndexOf(':');
        if (colon > 0 && !input.toLowerCase(Locale.ROOT).equals("minecraft" + input.substring(colon))) {
            try {
                data = Short.parseShort(input.substring(colon + 1));
                name = input.substring(0, colon);
            } catch (NumberFormatException ignored) {
                // minecraft:diamond, not a data value
            }
        }
        // Old matchMaterial doesn't know the namespace
        if (name.toLowerCase(Locale.ROOT).startsWith("minecraft:"))
            name = name.substring("minecraft:".length());
        final Material material = Material.matchMaterial(name);
        if (material == null || material == Material.AIR)
            return null;
        return new ItemStack(material, 1, data);
    }

    /**
     * Splits the amount into proper stacks and drops whatever doesn't fit at the player's feet.
     */
    private void give(Player target, ItemStack item, int amount) {
        final int stackSize = item.getMaxStackSize();
        while (amount > 0) {
            final ItemStack stack = item.clone();
            stack.setAmount(Math.min(amount, stackSize));
            amount -= stack.getAmount();
            for (ItemStack leftover : target.getInventory().addItem(stack).values())
                target.getWorld().dropItem(target.getLocation(), leftover);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            final String input = args[0].toLowerCase(Locale.ROOT);
            final List<String> list = new ArrayList<>();
            for (Material material : Material.values()) {
                if (material == Material.AIR) continue;
                final String name = material.name().toLowerCase(Locale.ROOT);
                if (name.startsWith(input) || ("minecraft:" + name).startsWith(input))
                    list.add(name);
            }
            return list;
        } else if (args.length == 2)
            return args[1].isEmpty() ? Arrays.asList("1", "16", "64") : Collections.<String>emptyList();
        else if (args.length == 3 && sender.hasPermission(getPermission() + ".others"))
            return RandomUtils.tabCompletePlayers(sender, args[2]);
        return Collections.emptyList();
    }

}
