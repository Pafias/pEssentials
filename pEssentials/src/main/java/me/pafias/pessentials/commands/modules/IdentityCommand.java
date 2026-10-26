package me.pafias.pessentials.commands.modules;

import com.destroystokyo.paper.profile.PlayerProfile;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import me.pafias.putils.Tasks;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import me.pafias.putils.builders.PlayerProfileBuilder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class IdentityCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('s', "silent", "No messages or actionbar"));

    public IdentityCommand() {
        super("identity", "essentials.identity", "Change your identity (disguise)", "/id <reset/<player>> [skin] [-s]", "id");
        disallowKnownPlayers = getPlugin().getConfig().getBoolean("identity.disallow_known_players");
        nameBlacklist = new HashSet<>(getPlugin().getConfig().getStringList("identity.name_blacklist"));
    }

    private final boolean disallowKnownPlayers;
    private final Set<String> nameBlacklist;

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean silent = parsed.has("silent");
        if (args.length == 0) {
            sender.sendMessage(CC.t("&c/" + label + " <reset/<name>> [skin] [-s]"));
            sender.sendMessage(CC.t("&6[skin] = the player whose skin you want to have"));
            sender.sendMessage(CC.t("&6[-s] = silent, no messages or actionbar"));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        final boolean hasSkin = args.length == 2;
        final User user = plugin.getSM().getUserManager().getUser(player.getUniqueId());
        if (args[0].equalsIgnoreCase("reset") || (args[0].equalsIgnoreCase(user.getOriginalGameProfile().getName()) && !hasSkin)) {
            if (!user.hasIdentity()) {
                send(sender, silent, CC.t("&cYou are already yourself"));
                return;
            }
            user.setIdentity(user.getOriginalGameProfile(), silent);
            send(sender, silent, CC.t("&aIdentity restored."));
        } else {
            final String name = args[0];
            if (name.length() > 16) {
                send(sender, silent, CC.t("&cName cannot be longer than 16 characters."));
                return;
            }
            if (RandomUtils.containsIgnoreCase(nameBlacklist, name)) {
                send(sender, silent, CC.t("&cYou cannot use that name."));
                return;
            }
            send(sender, silent, CC.t("&aProcessing..."));
            Tasks.runAsync(() -> {
                if (disallowKnownPlayers) {
                    final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(name);
                    if ((offlinePlayer.isOnline() || offlinePlayer.hasPlayedBefore()) && !offlinePlayer.equals(player)) {
                        send(sender, silent, CC.t("&cYou cannot use this name."));
                        return;
                    }
                }
                String skin = name;
                if (hasSkin)
                    skin = args[1];
                if (skin.length() > 16) {
                    send(sender, silent, CC.t("&cName of skin player cannot be longer than 16 characters."));
                    return;
                }
                try {
                    PlayerProfile skinProfile;
                    if (skin.equalsIgnoreCase(user.getOriginalGameProfile().getName()))
                        skinProfile = user.getOriginalGameProfile();
                    else
                        skinProfile = new PlayerProfileBuilder()
                                .setName(skin)
                                .setGenerateUuidFromName(false)
                                .setFetchProperties(true)
                                .build();

                    final PlayerProfile profile = new PlayerProfileBuilder()
                            .setProperties(skinProfile.getProperties())
                            .setUuid(user.getUUID())
                            .setName(name)
                            .build();

                    Tasks.runSync(() -> {
                        user.setIdentity(profile, silent);
                        send(sender, silent, CC.t("&aIdentity changed."));
                    });
                } catch (Exception ex) {
                    send(sender, silent, CC.t("&cSomething went wrong. &oDoes that player exist?"));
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
                        .toList()
                );
                return list;
            } else if (index == 1)
                return RandomUtils.tabCompletePlayers(sender, current);
            else return Collections.emptyList();
        });
    }

}
