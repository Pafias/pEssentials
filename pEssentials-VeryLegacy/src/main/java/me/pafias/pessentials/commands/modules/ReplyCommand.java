package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.UUID;

public class ReplyCommand extends ICommand {

    public ReplyCommand() {
        super("reply", null, "Reply", "/r <message>", "r");
        privateMessagingPreview = plugin.getConfig().getBoolean("private_messaging_preview", false);
    }

    private final boolean privateMessagingPreview;

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(CC.t("&c/" + label + " <message>"));
            return;
        }
        final TellCommand.Party from = TellCommand.Party.of(sender);
        final UUID lastId = TellCommand.msg.get(from.getId());
        if (lastId == null) {
            sender.sendMessage(CC.t("&cYou haven't messaged anybody recently!"));
            return;
        }
        final TellCommand.Party to = TellCommand.Party.of(lastId);
        if (to == null || (to.getPlayer() != null && !RandomUtils.canSee(sender, to.getPlayer()))) {
            sender.sendMessage(CC.t("&cThe person you were chatting with is no longer online!"));
            return;
        }
        final StringBuilder sb = new StringBuilder();
        for (String arg : args) sb.append(arg).append(" ");
        TellCommand.send(from, to, sb.toString());
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return TellCommand.preview(privateMessagingPreview, args);
    }

}
