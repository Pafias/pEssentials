package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.events.PlayerFrozenEvent;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

public class FreezeCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.silent());

    public FreezeCommand() {
        super("freeze", "essentials.freeze", "Freeze someone", "/freeze <player> [-s]");
    }

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        if (args.length < 1) {
            sender.sendMessage(CC.tf("&c/%s <player> [-s]", label));
            return;
        }
        final User target = plugin.getSM().getUserManager().getUser(args[0]);
        if (target == null || (sender instanceof Player senderPlayer && !senderPlayer.canSee(target.getPlayer()))) {
            sender.sendMessage(CC.t("&cPlayer not found!"));
            return;
        }
        if (target.isFrozen()) {
            sender.sendMessage(CC.t("&cPlayer already frozen!"));
            return;
        }
        target.setFrozen(true);
        if (!parsed.has("silent")) {
            target.getPlayer().sendMessage("");
            target.getPlayer().sendMessage(CC.tf("&cYou were frozen by &a%s", sender.getName()));
            target.getPlayer().sendMessage("");
        }
        sender.sendMessage(CC.tf("&aYou froze &c%s", target.getRealName()));
        plugin.getServer().getPluginManager().callEvent(new PlayerFrozenEvent(target, sender));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }

}
