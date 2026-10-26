package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.CC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class EnchanttableCommand extends ICommand {

    public EnchanttableCommand() {
        super("enchanttable", "essentials.enchanttable", "Open an enchanting table anywhere", "/enchanttable", "enchantingtable", "et");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        // No location means no bookshelves, so enchantments are capped at the lowest tier
        player.openEnchanting(null, true);
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
