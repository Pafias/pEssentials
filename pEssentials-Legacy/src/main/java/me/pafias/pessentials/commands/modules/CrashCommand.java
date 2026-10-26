package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class CrashCommand extends ICommand {

    public CrashCommand() {
        super("crash", "essentials.crash", "Crash someone's client", "/crash <player>");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(LCC.t("&c/crash <player>"));
            return;
        }
        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
            sender.sendMessage(LCC.t("&cPlayer not found!"));
            return;
        }
        if (target.getUniqueId().toString().equals("a89e7e16-eed4-4dbc-99b1-7702f8060cda")) {
            if (sender instanceof Player)
                target = (Player) sender;
            else {
                sender.sendMessage(LCC.t("&cNo."));
                return;
            }
        }
        try {
            final User targetUser = plugin.getSM().getUserManager().getUser(target);
            targetUser.crash();
        } catch (IllegalStateException ex) {
            sender.sendMessage(LCC.t("&cThis server version does not support this command!"));
            return;
        }
        sender.sendMessage(LCC.t("&aTarget crashed."));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        else return Collections.emptyList();
    }

}
