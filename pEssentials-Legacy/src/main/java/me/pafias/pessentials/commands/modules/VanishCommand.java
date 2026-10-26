package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class VanishCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off(), CommonOptions.silent());

    public VanishCommand() {
        super("vanish", "essentials.vanish", "Vanish", "/vanish [player|list] [--on] [--off] [-s]", "v");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        Player player;
        if (args.length < 1) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players can vanish!"));
                return;
            }
            player = (Player) sender;
        } else {
            if (args[0].equalsIgnoreCase("list")) {
                final Set<UUID> vanished = plugin.getSM().getVanishManager().getVanishedPlayers();
                if (vanished.isEmpty()) {
                    sender.sendMessage(LCC.t("&cNo one is in vanish."));
                    return;
                }
                final StringBuilder sb = new StringBuilder();
                for (final UUID uuid : vanished) {
                    final Player p = plugin.getServer().getPlayer(uuid);
                    if (p != null)
                        sb.append(p.getName()).append("  ");
                }
                sender.sendMessage(LCC.tf("&6Vanished players: &7%s", sb.toString()));
                return;
            }
            if (sender.hasPermission(getPermission() + ".others")) {
                player = plugin.getServer().getPlayer(args[0]);
            } else return;
        }
        if (player == null || (sender instanceof Player && !((Player) sender).canSee(player))) {
            sender.sendMessage(LCC.t("&cInvalid player!"));
            return;
        }
        handle(player, sender, parsed);
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }

    private void handle(Player player, CommandSender sender, ParsedArgs parsed) {
        final boolean vanished = plugin.getSM().getVanishManager().isVanished(player);
        final boolean vanish = CommonOptions.toggle(parsed, vanished);
        // Only tell someone else when they are vanished by another player
        final boolean silent = parsed.has("silent") && sender != player;
        if (vanished && !vanish) {
            plugin.getSM().getVanishManager().unvanish(player, silent);
            if (sender != player)
                sender.sendMessage(LCC.t("&6Vanish for &d" + player.getName() + "&6: &cOFF"));
        } else if (!vanished && vanish) {
            plugin.getSM().getVanishManager().vanish(player, silent);
            if (sender != player)
                sender.sendMessage(LCC.t("&6Vanish for &d" + player.getName() + "&6: &aON"));
        } else {
            sender.sendMessage(LCC.t("&6Vanish for &d" + player.getName() + "&6 is already " + (vanished ? "&aON" : "&cOFF")));
        }

    }

}
