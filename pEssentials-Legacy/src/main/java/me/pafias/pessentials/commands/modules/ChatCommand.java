package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.services.ChatManager;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class ChatCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off(), CommonOptions.silent());
    private static final List<String> SUBCOMMANDS = Arrays.asList("mute", "clear", "slow");
    private static final List<String> SLOW_SUGGESTIONS = Arrays.asList("off", "3", "5", "10", "30", "60");
    private static final int CLEAR_LINES = 100;

    public ChatCommand() {
        super("chat", "essentials.chat", "Mute, clear or slow down the chat", "/chat <mute|clear|slow> [-s]");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        if (args.length == 0) {
            help(sender, label);
            return;
        }
        // -s hides who did it from the announcement
        final String by = parsed.has("silent") ? "" : " &6by &d" + sender.getName();
        final ChatManager chat = plugin.getSM().getChatManager();
        switch (args[0].toLowerCase()) {
            case "mute": {
                final boolean muted = CommonOptions.toggle(parsed, chat.isMuted());
                if (muted == chat.isMuted()) {
                    sender.sendMessage(LCC.t(muted ? "&cChat is already muted." : "&cChat isn't muted."));
                    return;
                }
                chat.setMuted(muted);
                announce(muted ? "&6Chat has been &cmuted" + by + "&6." : "&6Chat has been &aunmuted" + by + "&6.");
                break;
            }
            case "clear": {
                final String blank = String.join("\n", Collections.nCopies(CLEAR_LINES, " "));
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.hasPermission(ChatManager.BYPASS_PERMISSION))
                        player.sendMessage(blank);
                }
                announce("&6Chat has been cleared" + by + "&6.");
                break;
            }
            case "slow":
                slow(sender, label, args, by, chat);
                break;
            default:
                help(sender, label);
        }
    }

    private void slow(CommandSender sender, String label, String[] args, String by, ChatManager chat) {
        if (args.length < 2) {
            sender.sendMessage(LCC.t(chat.getSlowSeconds() > 0
                    ? "&6Slow mode is on: one message every &d" + chat.getSlowSeconds() + "s&6."
                    : "&6Slow mode is off."));
            sender.sendMessage(LCC.tf("&7/%s slow <seconds|off>", label));
            return;
        }
        final int seconds;
        if (args[1].equalsIgnoreCase("off")) {
            seconds = 0;
        } else {
            try {
                seconds = Integer.parseInt(args[1].toLowerCase().replaceFirst("s$", ""));
            } catch (NumberFormatException ex) {
                sender.sendMessage(LCC.t("&cInvalid number of seconds."));
                return;
            }
            if (seconds < 0 || seconds > 3600) {
                sender.sendMessage(LCC.t("&cSlow mode must be between 0 and 3600 seconds."));
                return;
            }
        }
        chat.setSlowSeconds(seconds);
        announce(seconds > 0
                ? "&6Slow mode has been set to &d" + seconds + "s" + by + "&6."
                : "&6Slow mode has been turned &doff" + by + "&6.");
    }

    private void announce(String message) {
        Bukkit.broadcastMessage(LCC.t(message));
    }

    private void help(CommandSender sender, String label) {
        sender.sendMessage(LCC.tf("&2/%s mute [--on|--off] [-s] &7- Toggle whether players can chat", label));
        sender.sendMessage(LCC.tf("&2/%s clear [-s] &7- Clear the chat for everyone", label));
        sender.sendMessage(LCC.tf("&2/%s slow <seconds|off> [-s] &7- Limit how often players can send a message", label));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> {
            final List<String> options;
            if (index == 0)
                options = SUBCOMMANDS;
            else if (index == 1 && firstPositional(args).equalsIgnoreCase("slow"))
                options = SLOW_SUGGESTIONS;
            else
                return Collections.emptyList();
            final String lower = current.toLowerCase();
            return options.stream().filter(s -> s.startsWith(lower)).collect(Collectors.toList());
        });
    }

    private static String firstPositional(String[] args) {
        for (String arg : args) {
            if (!arg.startsWith("-")) return arg;
        }
        return "";
    }

}
