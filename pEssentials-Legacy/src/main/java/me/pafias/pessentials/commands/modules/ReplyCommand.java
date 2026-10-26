package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.Messageable;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class ReplyCommand extends ICommand {

    public ReplyCommand() {
        super("reply", null, "Reply", "/r <message>", "r");
        privateMessagingPreview = getPlugin().getConfig().getBoolean("private_messaging_preview", false);
    }

    private final boolean privateMessagingPreview;

    @Override
    public void commandHandler(CommandSender commandSender, Command command, String label, String[] args) {
        if (args.length < 1) {
            commandSender.sendMessage(LCC.t("&c/" + label + " <message>"));
        } else {
            final Messageable sender;
            if (commandSender instanceof Player) {
                sender = plugin.getSM().getUserManager().getUser((Player) commandSender);
            } else {
                sender = plugin.getSM().getUserManager().getConsoleUser();
            }
            if (!TellCommand.msg.containsKey(sender)) {
                commandSender.sendMessage(LCC.t("&cYou haven't messaged anybody recently!"));
                return;
            }
            final Messageable target = TellCommand.msg.get(sender);
            if (target == null || !target.isOnline()) {
                commandSender.sendMessage(LCC.t("&cThe person you were chatting with is no longer online!"));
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
            for (String arg : args) sb.append(arg).append(" ");
            final String message = sb.toString();
            final boolean colorize = sender.canColorize();

            if (!target.isIgnoringPMsFrom(sender) || sender.canBypassIgnore())
                target.message(false, TellCommand.format("&e[Tell] &c" + sender.getName() + "&6: ", message, colorize));
            sender.message(false, TellCommand.format("&e[Tell] &c" + sender.getName() + " &6-> &c" + target.getName() + "&6: ", message, colorize));
            if (target.isAfk())
                sender.message(true, "&9&o" + target.getName() + " &7&ois AFK and may not respond.");

            TellCommand.spy(sender, target, message, colorize);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (privateMessagingPreview) {
            final String message = String.join(" ", args).trim();
            if (message.isEmpty())
                return Collections.emptyList();
            return Collections.singletonList(LCC.t("&7Preview: &f" + message));
        } else
            return Collections.emptyList();
    }

}
