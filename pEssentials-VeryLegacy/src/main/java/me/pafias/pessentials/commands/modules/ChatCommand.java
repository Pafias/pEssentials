package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.services.ChatManager;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ChatCommand extends ICommand {

    private static final List<String> SUBCOMMANDS = Arrays.asList("mute", "clear", "slow");
    private static final List<String> SLOW_SUGGESTIONS = Arrays.asList("off", "3", "5", "10", "30", "60");
    private static final int CLEAR_LINES = 100;

    public ChatCommand() {
        super("chat", "essentials.chat", "Mute, clear or slow down the chat", "/chat <mute|clear|slow> [-s]");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs);
        final String[] args = flags.args();
        if (args.length == 0) {
            help(sender, label);
            return;
        }
        // -s hides who did it from the announcement
        final String by = flags.has("s", "silent") ? "" : " &6by &d" + sender.getName();
        final ChatManager chat = plugin.getSM().getChatManager();
        switch (args[0].toLowerCase()) {
            case "mute": {
                final boolean muted = flags.toggle(chat.isMuted());
                if (muted == chat.isMuted()) {
                    sender.sendMessage(CC.t(muted ? "&cChat is already muted." : "&cChat isn't muted."));
                    return;
                }
                chat.setMuted(muted);
                announce(muted ? "&6Chat has been &cmuted" + by + "&6." : "&6Chat has been &aunmuted" + by + "&6.");
                break;
            }
            case "clear": {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.hasPermission(ChatManager.BYPASS_PERMISSION)) continue;
                    for (int i = 0; i < CLEAR_LINES; i++)
                        player.sendMessage(" ");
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
            sender.sendMessage(CC.t(chat.getSlowSeconds() > 0
                    ? "&6Slow mode is on: one message every &d" + chat.getSlowSeconds() + "s&6."
                    : "&6Slow mode is off."));
            sender.sendMessage(CC.tf("&7/%s slow <seconds|off>", label));
            return;
        }
        final int seconds;
        if (args[1].equalsIgnoreCase("off")) {
            seconds = 0;
        } else {
            try {
                seconds = Integer.parseInt(args[1].toLowerCase().replaceFirst("s$", ""));
            } catch (NumberFormatException ex) {
                sender.sendMessage(CC.t("&cInvalid number of seconds."));
                return;
            }
            if (seconds < 0 || seconds > 3600) {
                sender.sendMessage(CC.t("&cSlow mode must be between 0 and 3600 seconds."));
                return;
            }
        }
        chat.setSlowSeconds(seconds);
        announce(seconds > 0
                ? "&6Slow mode has been set to &d" + seconds + "s" + by + "&6."
                : "&6Slow mode has been turned &doff" + by + "&6.");
    }

    private void announce(String message) {
        Bukkit.broadcastMessage(CC.t(message));
    }

    private void help(CommandSender sender, String label) {
        sender.sendMessage(CC.tf("&2/%s mute [--on|--off] [-s] &7- Toggle whether players can chat", label));
        sender.sendMessage(CC.tf("&2/%s clear [-s] &7- Clear the chat for everyone", label));
        sender.sendMessage(CC.tf("&2/%s slow <seconds|off> [-s] &7- Limit how often players can send a message", label));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        final List<String> options;
        if (args.length == 1)
            options = SUBCOMMANDS;
        else if (args.length == 2 && args[0].equalsIgnoreCase("slow"))
            options = SLOW_SUGGESTIONS;
        else
            return Collections.emptyList();
        final String lower = args[args.length - 1].toLowerCase();
        final List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.startsWith(lower)) matches.add(option);
        }
        return matches;
    }

}
