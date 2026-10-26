package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class DayCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('p', "personal", "Only change it for yourself"), CommonOptions.world());

    public DayCommand() {
        super("day", null, "Make it day", "/day [-w <world>] [-p]", "daytime");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final boolean personal = parsed.has("personal");
        if (sender.hasPermission("essentials.day") && !personal) {
            World world;
            final String worldName = parsed.get("world", parsed.arg(0));
            if (worldName != null)
                world = plugin.getServer().getWorld(worldName);
            else {
                world = plugin.getServer().getWorlds().get(0);
            }
            if (world == null) {
                sender.sendMessage(LCC.t("&cInvalid world!"));
                return;
            }
            world.setTime(0);
            sender.sendMessage(LCC.t("&6Time set to day (0 ticks) on world " + world.getName()));
        } else if (sender.hasPermission("essentials.day.personal")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            if (!player.isPlayerTimeRelative()) {
                player.resetPlayerTime();
                player.sendMessage(LCC.t("&6Personal time reset."));
            } else {
                player.setPlayerTime(0, false);
                player.sendMessage(LCC.t("&6Personal time set to day (0 ticks)"));
            }
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? CommonOptions.worlds(current) : Collections.emptyList());
    }

}
