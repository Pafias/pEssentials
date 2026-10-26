package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class FlyCommand extends ICommand {

    public FlyCommand() {
        super("fly", "essentials.fly", "Toggle flight for yourself or someone else", "/fly [player] [--on] [--off]", "flight");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs);
        final String[] args = flags.args();

        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cSpecify a player."));
                return;
            }
            final Player player = (Player) sender;
            setFlight(player, flags.toggle(player.getAllowFlight()));
            sendMessage(player, player);
            return;
        }

        if (!sender.hasPermission(getPermission() + ".others")) {
            sender.sendMessage(CC.t("&cYou do not have permission to do this."));
            return;
        }
        final Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null || !RandomUtils.canSee(sender, target)) {
            sender.sendMessage(CC.t("&cPlayer not found."));
            return;
        }
        setFlight(target, flags.toggle(target.getAllowFlight()));
        sendMessage(sender, target);
    }

    private void setFlight(Player player, boolean enabled) {
        player.setAllowFlight(enabled);
        if (!enabled)
            player.setFlying(false);
    }

    private void sendMessage(CommandSender sender, Player target) {
        sender.sendMessage(CC.t(target.getAllowFlight()
                ? "&6Flight &dtoggled on &6for &d" + target.getName()
                : "&6Flight &ctoggled off &6for &d" + target.getName()));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        return Collections.emptyList();
    }

}
