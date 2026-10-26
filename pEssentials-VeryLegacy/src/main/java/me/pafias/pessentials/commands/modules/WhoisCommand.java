package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.ChatUtil;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.util.Tasks;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WhoisCommand extends ICommand {

    public WhoisCommand() {
        super("whois", "essentials.whois", "Info on someone", "/whois <player>", "seen");
    }

    private static String formatEpochMillis(long millis) {
        return new SimpleDateFormat("dd MM yyyy @ HH:mm:ss").format(new Date(millis));
    }

    @Override
    public void commandHandler(@NotNull final CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull final String[] args) {
        if (args.length == 0) {
            sender.sendMessage(CC.t("&c/whois <player>"));
            return;
        }
        Tasks.runAsync(new Runnable() {
            @Override
            public void run() {
                @SuppressWarnings("deprecation") final OfflinePlayer offlinePlayer = plugin.getServer().getOfflinePlayer(args[0]);
                if (!offlinePlayer.isOnline() && !offlinePlayer.hasPlayedBefore()) {
                    sender.sendMessage(CC.t("&cSomething went wrong or that player has never been online before."));
                    return;
                }
                // Everything that touches the player itself goes back on the main thread
                Tasks.runSync(new Runnable() {
                    @Override
                    public void run() {
                        show(sender, offlinePlayer);
                    }
                });
            }
        });
    }

    private void show(CommandSender sender, OfflinePlayer offlinePlayer) {
        final Player online = offlinePlayer.getPlayer();
        final User user = online != null ? plugin.getSM().getUserManager().getUser(online) : null;

        sender.sendMessage("");
        // Offline players have no UUID on the oldest versions this runs on
        if (user != null)
            sender.sendMessage(CC.t("&6UUID: &7" + user.getUUID()));
        sender.sendMessage(CC.t("&6Name: &7" + offlinePlayer.getName()));
        if (user != null)
            sender.sendMessage(CC.t("&6Ping: &7" + Reflection.getPing(user.getPlayer())));
        sender.sendMessage(CC.t("&6First played: &7" + formatEpochMillis(offlinePlayer.getFirstPlayed())));
        sender.sendMessage(CC.t("&6Last seen: &7" + formatEpochMillis(online != null ? System.currentTimeMillis() : offlinePlayer.getLastPlayed())));
        final Location bedSpawnLocation = offlinePlayer.getBedSpawnLocation();
        if (bedSpawnLocation != null)
            sendLocation(sender, "Bed spawn location", bedSpawnLocation);
        sender.sendMessage("");
    }

    // Clicking teleports there. Sent as raw JSON chat, there's no chat component API on these versions
    private static void sendLocation(CommandSender sender, String name, Location location) {
        final String text = CC.tf("&6%s: &7%.2f, %.2f, %.2f in world %s", name, location.getX(), location.getY(), location.getZ(), location.getWorld().getName());
        final String teleport = String.format(Locale.ROOT, "/tp %.2f %.2f %.2f %s", location.getX(), location.getY(), location.getZ(), location.getWorld().getName());
        final String json = "{\"text\":" + ChatUtil.jsonString(text)
                + ",\"clickEvent\":{\"action\":\"run_command\",\"value\":" + ChatUtil.jsonString(teleport) + "}"
                + ",\"hoverEvent\":{\"action\":\"show_text\",\"value\":" + ChatUtil.jsonString(CC.t("&7&oClick to teleport here")) + "}}";
        if (!(sender instanceof Player) || !ChatUtil.sendJson((Player) sender, json))
            sender.sendMessage(text);
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1)
            return new ArrayList<>();
        final List<String> online = RandomUtils.tabCompletePlayers(sender, args[0]);
        if (!online.isEmpty())
            return online;
        final List<String> offline = new ArrayList<>();
        for (OfflinePlayer player : plugin.getServer().getOfflinePlayers())
            if (player.getName() != null && player.getName().toLowerCase().startsWith(args[0].toLowerCase()))
                offline.add(player.getName());
        return offline;
    }

}
