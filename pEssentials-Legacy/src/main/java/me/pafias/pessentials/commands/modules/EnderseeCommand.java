package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class EnderseeCommand extends ICommand {

    public EnderseeCommand() {
        super("endersee", "essentials.endersee", "See (and modify) someone's ender chest", "/endersee [player]", "ec", "enderchest");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        if (args.length == 0) {
            player.openInventory(player.getEnderChest());
            return;
        }
        if (!sender.hasPermission(getPermission() + ".others")) {
            sender.sendMessage(LCC.t("&cYou do not have permission to see other people's ender chests."));
            return;
        }
        final Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null || !player.canSee(target)) {
            sender.sendMessage(LCC.t("&cPlayer not found!"));
            return;
        }
        player.openInventory(target.getEnderChest());
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && sender.hasPermission(getPermission() + ".others"))
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        return Collections.emptyList();
    }

}
