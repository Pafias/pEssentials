package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AfkCommand extends ICommand {

    public AfkCommand() {
        super("afk", "essentials.afk", "Toggle your AFK status", "/afk [list] [--on] [--off]");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs);
        final String[] args = flags.args();
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            // Vanished players stay hidden from whoever can't see them
            final List<String> names = new ArrayList<>();
            // Through the online players, there's no looking up players by UUID before 1.7.5
            for (final Player p : plugin.getServer().getOnlinePlayers())
                if (plugin.getSM().getAfkManager().isAfk(p) && RandomUtils.canSee(sender, p))
                    names.add(p.getName());
            if (names.isEmpty()) {
                sender.sendMessage(CC.t("&cNo one is AFK."));
                return;
            }
            sender.sendMessage(CC.tf("&6AFK players: &7%s", RandomUtils.join(names.toArray(new String[0]), ", ")));
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players can toggle their AFK status!"));
                return;
            }
            final Player player = (Player) sender;
            final boolean isAfk = plugin.getSM().getAfkManager().isAfk(player);
            final boolean afk = flags.toggle(isAfk);
            if (isAfk && !afk)
                plugin.getSM().getAfkManager().unafk(player);
            else if (!isAfk && afk)
                plugin.getSM().getAfkManager().afk(player);
            else
                sender.sendMessage(CC.t("&6You are already " + (isAfk ? "&6AFK" : "&cnot &6AFK")));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && "list".startsWith(args[0].toLowerCase()))
            return Collections.singletonList("list");
        return Collections.emptyList();
    }

}
