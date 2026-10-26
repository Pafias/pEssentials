package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ItemCommand extends ICommand {

    // Same limit as vanilla /give
    private static final int MAX_STACKS = 100;

    public ItemCommand() {
        super("item", "essentials.item", "Get an item", "/item <item> [amount] [player]", "i", "giveitem");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        if (rawArgs.length == 0) {
            sender.sendMessage(CC.tf("&c/%s <item> [amount] [player]", label));
            return;
        }
        final String[] args = joinComponents(rawArgs);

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
            if (target == null || (sender instanceof Player senderPlayer && !senderPlayer.canSee(target))) {
                sender.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else if (sender instanceof Player player)
            target = player;
        else {
            sender.sendMessage(CC.tf("&c/%s <item> <amount> <player>", label));
            return;
        }

        give(target, item, amount);
        final String name = item.getType().getKey().getKey();
        if (target == sender)
            sender.sendMessage(CC.tf("&6Gave you &d%dx %s", amount, name));
        else
            sender.sendMessage(CC.tf("&6Gave &d%s %dx %s", target.getName(), amount, name));
    }

    /**
     * Item components can contain spaces, so glue the arguments back together until the brackets are closed.
     */
    private static String[] joinComponents(String[] args) {
        final StringBuilder item = new StringBuilder(args[0]);
        int depth = depth(args[0]);
        int i = 1;
        for (; i < args.length && depth > 0; i++) {
            item.append(' ').append(args[i]);
            depth += depth(args[i]);
        }
        final String[] joined = new String[args.length - i + 1];
        joined[0] = item.toString();
        System.arraycopy(args, i, joined, 1, args.length - i);
        return joined;
    }

    private static int depth(String arg) {
        int depth = 0;
        for (char c : arg.toCharArray()) {
            if (c == '[' || c == '{') depth++;
            else if (c == ']' || c == '}') depth--;
        }
        return depth;
    }

    /**
     * Accepts plain names (diamond, minecraft:diamond) and item components (diamond_sword[enchantments={sharpness:5}]).
     */
    private ItemStack parseItem(String input) {
        if (input.contains("[")) {
            try {
                final ItemStack item = plugin.getServer().getItemFactory().createItemStack(input);
                return item.getType().isAir() ? null : item;
            } catch (IllegalArgumentException | NoSuchMethodError ex) {
                return null;
            }
        }
        final Material material = Material.matchMaterial(input);
        if (material == null || !material.isItem() || material.isAir())
            return null;
        return new ItemStack(material);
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
            target.getInventory().addItem(stack).values()
                    .forEach(leftover -> target.getWorld().dropItem(target.getLocation(), leftover, drop -> drop.setOwner(target.getUniqueId())));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            final String input = args[0].toLowerCase();
            return Arrays.stream(Material.values())
                    .filter(m -> !m.isLegacy() && m.isItem() && !m.isAir())
                    .map(m -> m.getKey().getKey())
                    .filter(m -> m.startsWith(input) || ("minecraft:" + m).startsWith(input))
                    .toList();
        } else if (args.length == 2)
            return args[1].isEmpty() ? List.of("1", "16", "64") : Collections.emptyList();
        else if (args.length == 3 && sender.hasPermission(getPermission() + ".others"))
            return RandomUtils.tabCompletePlayers(sender, args[2]);
        return Collections.emptyList();
    }

}
