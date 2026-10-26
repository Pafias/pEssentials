package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class AnvilCommand extends ICommand {

    public AnvilCommand() {
        super("anvil", "essentials.anvil", "Open an anvil anywhere", "/anvil");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        try {
            ((Player) sender).openAnvil(null, true);
        } catch (LinkageError ex) {
            // Opening a working anvil is only possible through Paper's API, which older servers don't have
            sender.sendMessage(LCC.t("&cThis server version doesn't support that."));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
