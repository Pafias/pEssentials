package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class DayCommand extends ICommand {

    public DayCommand() {
        super("day", null, "Make it day", "/day [-w <world>] [-p]", "daytime");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs, "w", "world");
        if (sender.hasPermission("essentials.day") && !flags.has("p", "personal")) {
            // -w <world> or the world as the first argument, otherwise your own world, or the main one from console
            final String worldName = flags.value("w", "world", flags.args().length > 0 ? flags.args()[0] : null);
            final World world = worldName != null ? plugin.getServer().getWorld(worldName)
                    : sender instanceof Player ? ((Player) sender).getWorld() : plugin.getServer().getWorlds().get(0);
            if (world == null) {
                sender.sendMessage(CC.t("&cInvalid world!"));
                return;
            }
            world.setTime(0);
            sender.sendMessage(CC.t("&6Time set to day (0 ticks) on world " + world.getName()));
        } else if (sender.hasPermission("essentials.day.personal")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            if (!player.isPlayerTimeRelative()) {
                player.resetPlayerTime();
                player.sendMessage(CC.t("&6Personal time reset."));
            } else {
                player.setPlayerTime(0, false);
                player.sendMessage(CC.t("&6Personal time set to day (0 ticks)"));
            }
        }
        return;
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
