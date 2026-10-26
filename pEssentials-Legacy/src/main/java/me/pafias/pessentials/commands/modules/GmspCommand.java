package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class GmspCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('s', "silent", "Don't notify the target"));

    public GmspCommand() {
        super("gmsp", "essentials.gamemode", "Gamemode spectator", "/gmsp [player] [-s]", "gm3");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean silent = parsed.has("silent");
        if (!sender.hasPermission(GamemodeCommand.gamemodePermissions.get(GameMode.SPECTATOR))) {
            sender.sendMessage(LCC.t("&cYou do not have permission for this gamemode!"));
            return;
        }
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(LCC.t("&6Gamemode: &aspectator"));
        } else {
            if (!sender.hasPermission(getPermission() + ".others")) {
                sender.sendMessage(LCC.t("&cYou do not have permission to change other players' gamemodes!"));
                return;
            }
            if (args[0].equalsIgnoreCase("@a") || args[0].equalsIgnoreCase("*"))
                plugin.getServer().getOnlinePlayers().forEach(p -> {
                    p.setGameMode(GameMode.SPECTATOR);
                    if (!silent)
                        p.sendMessage(LCC.t("&6Gamemode: &aspectator"));
                });
            else {
                final Player target = plugin.getServer().getPlayer(args[0]);
                if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                    sender.sendMessage(LCC.t("&cPlayer not found!"));
                    return;
                }
                target.setGameMode(GameMode.SPECTATOR);
                if (!silent)
                    target.sendMessage(LCC.t("&6Gamemode: &aspectator"));
                sender.sendMessage(LCC.tf("&6Gamemode for &7%s&6: &aspectator", target.getName()));
            }
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }

}
