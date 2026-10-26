package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class SunCommand extends ICommand {

    public SunCommand() {
        super("sun", null, "Make it sun", "/sun [-w <world>] [-p]", "sunny");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs, "w", "world");
        if (sender.hasPermission("essentials.sun") && !flags.has("p", "personal")) {
            // -w <world> or the world as the first argument, otherwise your own world, or the main one from console
            final String worldName = flags.value("w", "world", flags.args().length > 0 ? flags.args()[0] : null);
            final World world = worldName != null ? plugin.getServer().getWorld(worldName)
                    : sender instanceof Player ? ((Player) sender).getWorld() : plugin.getServer().getWorlds().get(0);
            if (world == null) {
                sender.sendMessage(CC.t("&cInvalid world!"));
                return;
            }
            world.setWeatherDuration(0);
            world.setStorm(false);
            world.setThundering(false);
            sender.sendMessage(CC.t("&6Weather cleared."));
        } else if (sender.hasPermission("essentials.sun.personal")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            if (player.getPlayerWeather() != null && player.getPlayerWeather().equals(WeatherType.CLEAR)) {
                player.resetPlayerWeather();
                player.sendMessage(CC.t("&6Personal weather reset."));
            } else {
                player.setPlayerWeather(WeatherType.CLEAR);
                player.sendMessage(CC.t("&6Personal weather set to clear"));
            }
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
