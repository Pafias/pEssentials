package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.CC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class SocialspyCommand extends ICommand {

    public SocialspyCommand() {
        super("socialspy", "essentials.socialspy", "Spy on private messages", "/socialspy");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        final User player = plugin.getSM().getUserManager().getUser((Player) sender);
        player.setSpyingDms(!player.isSpyingDms());
        sender.sendMessage(CC.t("&6SocialSpy: " + (player.isSpyingDms() ? "&aON" : "&cOFF")));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
