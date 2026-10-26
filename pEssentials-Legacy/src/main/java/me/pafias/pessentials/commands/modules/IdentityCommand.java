package me.pafias.pessentials.commands.modules;

import com.mojang.authlib.GameProfile;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.GameProfileBuilder;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.UUIDFetcher;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Collectors;

public class IdentityCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(
            Option.flag('s', "silent", "No messages or actionbar"),
            Option.flag('f', "force", "Force a skin fetch from mojang (usually not needed)")
    );

    public IdentityCommand() {
        super("identity", "essentials.identity", "Change your identity (disguise)", "/id <reset/<player>> [skin] [-s] [-f]", "id");
        nameBlacklist = new HashSet<>(getPlugin().getConfig().getStringList("identity.name_blacklist"));
        disallowKnownPlayers = getPlugin().getConfig().getBoolean("identity.disallow_known_players");
    }

    private final Set<String> nameBlacklist;
    private final boolean disallowKnownPlayers;

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean silent = parsed.has("silent");
        final boolean force = parsed.has("force");
        if (args.length == 0) {
            sender.sendMessage(LCC.t("&c/" + label + " <reset/<name>> [skin] [-s] [-f]"));
            sender.sendMessage(LCC.t("&6[skin] = the player whose skin you want to have"));
            sender.sendMessage(LCC.t("&6[-s] = silent, no messages or actionbar"));
            sender.sendMessage(LCC.t("&6[-f] = force a skin fetch from mojang (usually not needed)"));
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        final User user = plugin.getSM().getUserManager().getUser(player.getUniqueId());
        final boolean hasSkin = args.length == 2;
        if (args[0].equalsIgnoreCase("reset") || (args[0].equalsIgnoreCase(user.getOriginalGameProfile().getName()) && !hasSkin)) {
            if (!user.hasIdentity()) {
                send(sender, silent, LCC.t("&cYou are already yourself"));
                return;
            }
            user.setIdentity(user.getOriginalGameProfile(), silent);
            send(sender, silent, LCC.t("&aIdentity restored."));
        } else {
            final String name = args[0];
            if (name.length() > 16) {
                send(sender, silent, LCC.t("&cName cannot be longer than 16 characters."));
                return;
            }
            if (RandomUtils.containsIgnoreCase(nameBlacklist, name)) {
                send(sender, silent, LCC.t("&cYou cannot use that name."));
                return;
            }
            final String skin = hasSkin ? args[1] : name;
            if (skin.length() > 16) {
                send(sender, silent, LCC.t("&cName of skin player cannot be longer than 16 characters."));
                return;
            }
            send(sender, silent, LCC.t("&aProcessing..."));
            Tasks.runAsync(() -> {
                if (disallowKnownPlayers) {
                    final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(name);
                    if ((offlinePlayer.isOnline() || offlinePlayer.hasPlayedBefore()) && !offlinePlayer.getUniqueId().equals(player.getUniqueId())) {
                        send(sender, silent, LCC.t("&cYou cannot use this name."));
                        return;
                    }
                }
                try {
                    final GameProfile profile = new GameProfile(user.getUUID(), name);
                    final GameProfile skinGP = skin.equalsIgnoreCase(user.getOriginalGameProfile().getName()) ? user.getOriginalGameProfile() : GameProfileBuilder.fetch(UUIDFetcher.getUUID(skin), force);
                    skinGP.getProperties().keySet().forEach(key -> skinGP.getProperties().get(key).forEach(property -> profile.getProperties().put(key, property)));
                    Tasks.runSync(() -> {
                        user.setIdentity(profile, silent);
                        send(sender, silent, LCC.t("&aIdentity changed."));
                    });
                } catch (Exception ex) {
                    send(sender, silent, LCC.t("&cSomething went wrong. &oDoes that player exist?"));
                }
            });
        }
    }

    private void send(CommandSender sender, boolean silent, String message) {
        if (!silent)
            sender.sendMessage(message);
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> {
            if (index == 0) {
                List<String> list = new ArrayList<>();
                list.add("reset");
                list.addAll(plugin.getServer().getOnlinePlayers()
                        .stream()
                        .filter(p -> ((Player) sender).canSee(p))
                        .map(Player::getName)
                        .filter(n -> n.toLowerCase().startsWith(current.toLowerCase()))
                        .collect(Collectors.toList())
                );
                return list;
            } else if (index == 1)
                return RandomUtils.tabCompletePlayers(sender, current);
            else return Collections.emptyList();
        });
    }

}
