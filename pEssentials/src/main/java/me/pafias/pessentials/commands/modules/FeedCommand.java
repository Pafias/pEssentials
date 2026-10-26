package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class FeedCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('s', "silent", "Don't notify the target"));

    public FeedCommand() {
        super("feed", "essentials.feed", "Feed someone", "/feed [player] [-s]");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean silent = parsed.has("silent");
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(CC.t("&cOnly players!"));
                return;
            }
            player.setFoodLevel(20);
            sender.sendMessage(CC.t("&6Fed!"));
        } else {
            if (sender.hasPermission(getPermission() + ".others")) {
                if (args[0].equalsIgnoreCase("@a") || args[0].equalsIgnoreCase("*")) {
                    plugin.getServer().getOnlinePlayers().forEach(p -> {
                        p.setFoodLevel(20);
                        if (!silent)
                            p.sendMessage(CC.t("&6You have been fed!"));
                    });
                    sender.sendMessage(CC.t("&6Players fed."));
                } else {
                    final Player target = plugin.getServer().getPlayer(args[0]);
                    if (target == null || (sender instanceof Player senderPlayer && !senderPlayer.canSee(target))) {
                        sender.sendMessage(CC.t("&cPlayer not found!"));
                        return;
                    }
                    target.setFoodLevel(20);
                    if (!silent)
                        target.sendMessage(CC.t("&6You have been fed!"));
                    sender.sendMessage(CC.t("&6Fed &d" + target.getName()));
                }
            }
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }

}
