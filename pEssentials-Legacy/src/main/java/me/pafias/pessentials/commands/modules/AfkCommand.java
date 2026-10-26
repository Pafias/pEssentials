package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class AfkCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public AfkCommand() {
        super("afk", "essentials.afk", "Toggle your AFK status", "/afk");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            // Vanished players stay hidden from whoever can't see them
            final Player senderPlayer = sender instanceof Player ? (Player) sender : null;
            final List<String> names = new ArrayList<>();
            for (final UUID uuid : plugin.getSM().getAfkManager().getAfkPlayers()) {
                final Player p = plugin.getServer().getPlayer(uuid);
                if (p != null && (senderPlayer == null || senderPlayer.canSee(p)))
                    names.add(p.getName());
            }
            if (names.isEmpty()) {
                sender.sendMessage(LCC.t("&cNo one is AFK."));
                return;
            }
            sender.sendMessage(LCC.tf("&6AFK players: &7%s", String.join(", ", names)));
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players can toggle their AFK status!"));
                return;
            }
            final Player player = (Player) sender;
            final boolean isAfk = plugin.getSM().getAfkManager().isAfk(player);
            final boolean afk = CommonOptions.toggle(parsed, isAfk);
            if (isAfk && !afk)
                plugin.getSM().getAfkManager().unafk(player);
            else if (!isAfk && afk)
                plugin.getSM().getAfkManager().afk(player);
            else {
                sender.sendMessage(LCC.t("&6You are already " + (isAfk ? "&6AFK" : "&cnot &6AFK")));
            }
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 && "list".startsWith(current.toLowerCase())
                ? Collections.singletonList("list")
                : Collections.<String>emptyList());
    }

}
