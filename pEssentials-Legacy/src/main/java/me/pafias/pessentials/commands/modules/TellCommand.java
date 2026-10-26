package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.Messageable;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.services.UserManager;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

public class TellCommand extends ICommand {

    public TellCommand() {
        super("tell", null, "Private messaging", "/tell <player> <message>", "t", "whisper", "w", "message", "msg");
        privateMessagingPreview = getPlugin().getConfig().getBoolean("private_messaging_preview", false);
    }

    private final boolean privateMessagingPreview;

    public final static Map<Messageable, Messageable> msg = new WeakHashMap<>();

    @Override
    public void commandHandler(CommandSender commandSender, Command command, String label, String[] args) {
        if (args.length < 2)
            commandSender.sendMessage(LCC.t("&c/" + label + " <player> <message>"));
        else {
            final UserManager userManager = plugin.getSM().getUserManager();
            final Messageable sender;
            if (commandSender instanceof Player) {
                sender = userManager.getUser((Player) commandSender);
            } else {
                sender = userManager.getConsoleUser();
            }
            final Messageable target;
            if (args[0].equals(userManager.getConsoleUser().getName()) && commandSender.hasPermission("essentials.tell.console")) {
                target = userManager.getConsoleUser();
            } else {
                // Only get the user if you're either console, or if you can see them (accounting for vanish)
                Predicate<User> predicate = user -> (!(commandSender instanceof Player)) || ((Player) commandSender).canSee(user.getPlayer());
                target = userManager.getUser(args[0], predicate);
            }
            if (target == null) {
                commandSender.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
            if (target.isBlockingPMs() && !sender.canBypassMsgtoggle()) {
                commandSender.sendMessage(LCC.t("&cThat player has private messages turned off."));
                return;
            }
            if (target.isBlockingPMsFrom(sender) && !sender.canBypassBlock()) {
                commandSender.sendMessage(LCC.t("&cYou cannot message this player."));
                return;
            }
            final StringBuilder sb = new StringBuilder();
            for (int i = 1; i < args.length; i++)
                sb.append(args[i]).append(" ");
            final String message = sb.toString();

            final boolean colorize = sender.canColorize();
            final boolean notIgnored = !target.isIgnoringPMsFrom(sender) || sender.canBypassIgnore();

            if (notIgnored)
                target.message(false, format("&e[Tell] &c" + sender.getName() + "&6: ", message, colorize));
            sender.message(false, format("&e[Tell] &c" + sender.getName() + " &6-> &c" + target.getName() + "&6: ", message, colorize));
            if (target.isAfk())
                sender.message(true, "&9&o" + target.getName() + " &7&ois AFK and may not respond.");

            msg.put(sender, target);
            if (notIgnored)
                msg.put(target, sender);

            spy(sender, target, message, colorize);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        else {
            if (privateMessagingPreview) {
                final StringBuilder sb = new StringBuilder();
                for (int i = 1; i < args.length; i++)
                    sb.append(args[i]).append(" ");
                final String message = sb.toString().trim();
                if (message.isEmpty())
                    return Collections.emptyList();
                return Collections.singletonList(LCC.t("&7Preview: &f" + message));
            } else
                return Collections.emptyList();
        }
    }

    // Colors the prefix, and the message too if the sender is allowed to use colors
    static String format(String prefix, String message, boolean colorize) {
        return colorize ? LCC.t(prefix + message) : LCC.t(prefix) + message;
    }

    static void spy(Messageable sender, Messageable target, String message, boolean colorize) {
        final UserManager userManager = pEssentials.get().getSM().getUserManager();
        Tasks.runAsync(() -> {
            final String spyMessage = format("&b&o[SocialSpy] &c&o" + sender.getName() + " &6&o-> &c&o" + target.getName() + "&6&o: ",
                    colorize ? "&o" + message : message, colorize);
            for (User spy : userManager.getUsers().values()) {
                if (spy.isSpyingDms() && sender != spy && target != spy) {
                    spy.message(false, spyMessage);
                }
            }
        });
    }

}
