package me.pafias.pessentials.commands.modules;

import com.destroystokyo.paper.ClientOption;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.BukkitPlayerManager;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;

public class WhoisCommand extends ICommand {

    public WhoisCommand() {
        super("whois", "essentials.whois", "Info on someone", "/whois <player>", "seen");
    }

    private static String formatEpochMillis(long millis) {
        return new SimpleDateFormat("dd MM yyyy @ HH:mm:ss").format(new Date(millis));
    }

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(LCC.t("&c/whois <player>"));
            return;
        }
        Tasks.runAsync(() -> {
            final OfflinePlayer offlinePlayer = findPlayer(args[0]);
            if (offlinePlayer == null) {
                sender.sendMessage(LCC.t("&cSomething went wrong or that player has never been online before."));
                return;
            }
            // Everything that touches the player itself goes back on the main thread
            Tasks.runSync(() -> show(sender, offlinePlayer));
        });
    }

    private OfflinePlayer findPlayer(String input) {
        try {
            return BukkitPlayerManager.getOfflinePlayerByInput(input);
        } catch (Throwable t) {
            // pUtils' lookup leans on newer APIs, so old servers only find players who joined before
            @SuppressWarnings("deprecation") final OfflinePlayer player = plugin.getServer().getOfflinePlayer(input);
            return player.isOnline() || player.hasPlayedBefore() ? player : null;
        }
    }

    private void show(CommandSender sender, OfflinePlayer offlinePlayer) {
        User user = null;
        if (offlinePlayer.isOnline())
            user = plugin.getSM().getUserManager().getUser(offlinePlayer.getUniqueId());

        sender.sendMessage("");
        sender.sendMessage(LCC.t("&6UUID: &7" + offlinePlayer.getUniqueId()));
        if (user != null && user.hasIdentity()) {
            sender.sendMessage(LCC.t("&6Real name: &7" + user.getRealName()));
            sender.sendMessage(LCC.t("&6Disguised name: &7" + user.getName()));
        } else
            sender.sendMessage(LCC.t("&6Name: &7" + offlinePlayer.getName()));
        if (user != null)
            sender.sendMessage(LCC.t("&6Ping: &7" + Reflection.getPing(user.getPlayer())));
        sender.sendMessage(LCC.t("&6First played: &7" + formatEpochMillis(offlinePlayer.getFirstPlayed())));
        // Last login and last seen are Paper 1.15+, before that there's only when they last played
        final String lastLogin = optional(() -> formatEpochMillis(offlinePlayer.getLastLogin()));
        if (lastLogin != null)
            sender.sendMessage(LCC.t("&6Last login: &7" + lastLogin));
        final String lastSeen = optional(() -> formatEpochMillis(offlinePlayer.getLastSeen()));
        sender.sendMessage(LCC.t("&6Last seen: &7" + (lastSeen != null ? lastSeen : formatEpochMillis(offlinePlayer.getLastPlayed()))));
        // Last death location is 1.19+
        final Location lastDeathLocation = optional(() -> offlinePlayer.getLastDeathLocation());
        if (lastDeathLocation != null)
            sendLocation(sender, "Last death location", lastDeathLocation);
        final Location bedSpawnLocation = optional(() -> offlinePlayer.getBedSpawnLocation());
        if (bedSpawnLocation != null)
            sendLocation(sender, "Bed spawn location", bedSpawnLocation);
        if (user != null) {
            final Player player = user.getPlayer();
            if (plugin.getServer().getPluginManager().isPluginEnabled("ViaVersion")) {
                final String version = optional(() -> viaVersion(player));
                if (version != null)
                    sender.sendMessage(LCC.t("&6Minecraft version: &7" + version));
            }
            // Client options are Paper 1.16+, and a few of them newer still
            final List<String> options = new ArrayList<>();
            addOption(options, "Brand name", () -> player.getClientBrandName());
            addOption(options, "Language", () -> player.getClientOption(ClientOption.LOCALE));
            addOption(options, "Chat visibility", () -> player.getClientOption(ClientOption.CHAT_VISIBILITY).name().toLowerCase(Locale.ROOT));
            addOption(options, "View distance", () -> player.getClientOption(ClientOption.VIEW_DISTANCE));
            addOption(options, "Chat colors enabled", () -> player.getClientOption(ClientOption.CHAT_COLORS_ENABLED));
            addOption(options, "Main hand", () -> player.getClientOption(ClientOption.MAIN_HAND));
            addOption(options, "Skin parts", () -> player.getClientOption(ClientOption.SKIN_PARTS).getRaw());
            addOption(options, "Allowing server listing", () -> player.getClientOption(ClientOption.ALLOW_SERVER_LISTINGS));
            addOption(options, "Text filtering enabled", () -> player.getClientOption(ClientOption.TEXT_FILTERING_ENABLED));
            if (!options.isEmpty()) {
                sender.sendMessage(LCC.t("&6Client options:"));
                for (String option : options)
                    sender.sendMessage(option);
            }
        }
        sender.sendMessage("");
    }

    // Through reflection, ViaVersion's API is built for newer Java than this module
    private static String viaVersion(Player player) throws ReflectiveOperationException {
        final Object api = Class.forName("com.viaversion.viaversion.api.Via").getMethod("getAPI").invoke(null);
        final Object version = api.getClass().getMethod("getPlayerProtocolVersion", UUID.class).invoke(api, player.getUniqueId());
        return (String) version.getClass().getMethod("getName").invoke(version);
    }

    private static void addOption(List<String> options, String name, Callable<Object> value) {
        final Object result = optional(value);
        if (result != null)
            options.add(LCC.t("  &b- " + name + ": &7" + result));
    }

    // Clicking teleports there, through the BungeeCord chat API that every Spigot since 1.8 has
    private static void sendLocation(CommandSender sender, String name, Location location) {
        final String text = LCC.tf("&6%s: &7%.2f, %.2f, %.2f in world %s", name, location.getX(), location.getY(), location.getZ(), location.getWorld().getName());
        if (!(sender instanceof Player)) {
            sender.sendMessage(text);
            return;
        }
        final TextComponent component = new TextComponent(TextComponent.fromLegacyText(text));
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{new TextComponent(LCC.t("&7&oClick to teleport here"))}));
        component.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                String.format(Locale.ROOT, "/tp %.2f %.2f %.2f %s", location.getX(), location.getY(), location.getZ(), location.getWorld().getName())));
        try {
            ((Player) sender).spigot().sendMessage(component);
        } catch (Throwable t) {
            sender.sendMessage(text);
        }
    }

    // Null when this server version doesn't have it. Pass a lambda, not a method reference:
    // a method reference to something missing already fails where it's written, outside the try
    private static <T> T optional(Callable<T> value) {
        try {
            return value.call();
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1)
            return Collections.emptyList();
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
