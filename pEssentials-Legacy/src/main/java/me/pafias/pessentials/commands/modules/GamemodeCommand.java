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

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class GamemodeCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('s', "silent", "Don't notify the target"));

    public GamemodeCommand() {
        super("gamemode", "essentials.gamemode", "Gamemode", "/gamemode <gamemode> [player] [-s]", "gm");
    }

    public final static Map<GameMode, String> gamemodePermissions = new HashMap<>();

    static {
        for (GameMode gameMode : GameMode.values())
            gamemodePermissions.put(gameMode, "essentials.gamemode." + gameMode.name().toLowerCase());
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean silent = parsed.has("silent");
        if (args.length == 0) {
            sender.sendMessage(LCC.t("&c/" + label + " <gamemode> [player] [-s]"));
            return;
        } else if (args.length == 1) {
            GameMode gamemode = null;
            try {
                gamemode = GameMode.getByValue(Integer.parseInt(args[0]));
            } catch (NumberFormatException ex) {
                try {
                    for (GameMode gm : GameMode.values())
                        if (gm.name().toLowerCase().startsWith(args[0].toLowerCase())) {
                            gamemode = gm;
                            break;
                        }
                } catch (IllegalArgumentException exx) {
                    sender.sendMessage(LCC.t("&cInvalid gamemode!"));
                    return;
                }
            }
            if (gamemode == null) {
                sender.sendMessage(LCC.t("&cInvalid gamemode!"));
                return;
            }
            if (!sender.hasPermission(gamemodePermissions.get(gamemode))) {
                sender.sendMessage(LCC.t("&cYou do not have permission for this gamemode!"));
                return;
            }
            ((Player) sender).setGameMode(gamemode);
            sender.sendMessage(LCC.tf("&6Gamemode: &a%s", gamemode.name().toLowerCase()));
        } else {
            if (!sender.hasPermission(getPermission() + ".others")) {
                sender.sendMessage(LCC.t("&cYou do not have permission to change other players' gamemodes!"));
                return;
            }
            GameMode gamemode = parseGamemode(args[0]);
            if (gamemode == null) {
                sender.sendMessage(LCC.t("&cInvalid gamemode!"));
                return;
            }
            if (!sender.hasPermission(gamemodePermissions.get(gamemode))) {
                sender.sendMessage(LCC.t("&cYou do not have permission for this gamemode!"));
                return;
            }
            if (args[1].equalsIgnoreCase("@a") || args[1].equalsIgnoreCase("*")) {
                final GameMode finalGamemode = gamemode;
                plugin.getServer().getOnlinePlayers().forEach(p -> {
                    p.setGameMode(finalGamemode);
                    if (!silent)
                        p.sendMessage(LCC.t("&6Gamemode: &a" + finalGamemode.name().toLowerCase()));
                });
            } else {
                final Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                    sender.sendMessage(LCC.t("&cPlayer not found!"));
                    return;
                }
                target.setGameMode(gamemode);
                if (!silent)
                    target.sendMessage(LCC.tf("&6Gamemode: &a%s", gamemode.name().toLowerCase()));
                sender.sendMessage(LCC.tf("&6Gamemode for &7%s&6: &a%s", target.getName(), gamemode.name().toLowerCase()));
            }
        }
    }

    private GameMode parseGamemode(String input) {
        if (input == null || input.isEmpty()) return null;
        try {
            // Try parsing by number
            return GameMode.getByValue(Integer.parseInt(input));
        } catch (NumberFormatException ex) {
            // Then try parsing by name
            for (GameMode gm : GameMode.values())
                if (gm.name().startsWith(input.toUpperCase()))
                    return gm;
        }
        return null;
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> {
            if (index == 0)
                return Stream.of(GameMode.values())
                        .filter(gamemode -> sender.hasPermission(gamemodePermissions.get(gamemode)))
                        .map(gamemode -> gamemode.name().toLowerCase())
                        .filter(s -> s.toLowerCase().startsWith(current.toLowerCase()))
                        .collect(Collectors.toList());
            else if (index == 1 && sender.hasPermission(getPermission() + ".others"))
                return RandomUtils.tabCompletePlayers(sender, current);
            else return Collections.emptyList();
        });
    }

}
