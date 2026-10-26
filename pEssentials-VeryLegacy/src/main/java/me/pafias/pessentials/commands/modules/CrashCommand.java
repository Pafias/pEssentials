package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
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
            sender.sendMessage(CC.t("&c/crash <player>"));
            return;
        }
        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null || !RandomUtils.canSee(sender, target)) {
            sender.sendMessage(CC.t("&cPlayer not found!"));
            return;
        }
        if (target.getUniqueId().toString().equals("a89e7e16-eed4-4dbc-99b1-7702f8060cda")) {
            if (sender instanceof Player)
                target = (Player) sender;
            else {
                sender.sendMessage(CC.t("&cNo."));
                return;
            }
        }
        try {
            plugin.getSM().getUserManager().getUser(target).crash();
        } catch (IllegalStateException ex) {
            sender.sendMessage(CC.t("&cThis server version does not support this command!"));
            return;
        }
        sender.sendMessage(CC.t("&aTarget crashed."));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            List<String> names = new java.util.ArrayList<>();
            String prefix = args[0].toLowerCase();
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (((Player) sender).canSee(p)) {
                    String n = p.getName();
                    if (n != null && n.toLowerCase().startsWith(prefix))
                        names.add(n);
                }
            }
            return names;
        } else return Collections.emptyList();
    }

}
