package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collections;
import java.util.List;

public class NightvisionCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public NightvisionCommand() {
        super("nightvision", "essentials.nightvision", "Nightvision", "/nv [player] [--on] [--off]", "nv");
    }

    private void setNightvision(Player player, ParsedArgs parsed) {
        if (!CommonOptions.toggle(parsed, player.hasPotionEffect(PotionEffectType.NIGHT_VISION))) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        } else {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 1000000, 1, false, false));
        }
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players!"));
                return;
            }
            setNightvision((Player) sender, parsed);
        } else if (sender.hasPermission(getPermission() + ".others")) {
            final Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null || (sender instanceof Player senderPlayer && !senderPlayer.canSee(target))) {
                sender.sendMessage(CC.t("&cPlayer not found."));
                return;
            }
            setNightvision(target, parsed);
            sender.sendMessage(CC.tf("&6Nightvision for %s: %s", target.getName(), target.hasPotionEffect(PotionEffectType.NIGHT_VISION) ? CC.t("&aON") : CC.t("&cOFF")));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 && sender.hasPermission(getPermission() + ".others")
                ? RandomUtils.tabCompletePlayers(sender, current)
                : Collections.emptyList());
    }

}
