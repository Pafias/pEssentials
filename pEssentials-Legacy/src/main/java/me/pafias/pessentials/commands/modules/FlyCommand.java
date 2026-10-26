package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class FlyCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public FlyCommand() {
        super(
                "fly",
                "essentials.fly",
                "Toggle flight for yourself or someone else",
                "/fly [player] [--on] [--off]",
                "flight"
        );
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();

        // /fly (self)
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cSpecify a player."));
                return;
            }
            final Player player = (Player) sender;

            setFlight(player, CommonOptions.toggle(parsed, player.getAllowFlight()));
            sendMessage(player, player);
            return;
        }

        // /fly <player>
        if (!sender.hasPermission(getPermission() + ".others")) {
            sender.sendMessage(LCC.t("&cYou do not have permission to do this."));
            return;
        }

        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
            sender.sendMessage(LCC.t("&cPlayer not found."));
            return;
        }

        setFlight(target, CommonOptions.toggle(parsed, target.getAllowFlight()));
        sendMessage(sender, target);
    }

    // ====================================================
    // Utility
    // ====================================================

    private void setFlight(Player player, boolean enabled) {
        player.setAllowFlight(enabled);

        if (!enabled) {
            player.setFlying(false);
        }
    }

    private void sendMessage(CommandSender sender, Player target) {
        boolean enabled = target.getAllowFlight();

        sender.sendMessage(LCC.t(
                enabled
                        ? "&6Flight &dtoggled on &6for &d" + target.getName()
                        : "&6Flight &ctoggled off &6for &d" + target.getName()
        ));
    }

    // ====================================================
    // TAB COMPLETE
    // ====================================================

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }
}