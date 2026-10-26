package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Flags;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collections;
import java.util.List;

public class NightvisionCommand extends ICommand {

    public NightvisionCommand() {
        super("nightvision", "essentials.nightvision", "Nightvision", "/nv [player] [--on] [--off]", "nv");
    }

    private void setNightvision(Player player, Flags flags) {
        if (!flags.toggle(player.hasPotionEffect(PotionEffectType.NIGHT_VISION))) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        } else {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 1000000, 1, false));
        }
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs);
        final String[] args = flags.args();
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players!"));
                return;
            }
            setNightvision((Player) sender, flags);
        } else if (sender.hasPermission(getPermission() + ".others")) {
            final Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null || !RandomUtils.canSee(sender, target)) {
                sender.sendMessage(CC.t("&cPlayer not found."));
                return;
            }
            setNightvision(target, flags);
            sender.sendMessage(CC.tf("&6Nightvision for %s: %s", target.getName(), target.hasPotionEffect(PotionEffectType.NIGHT_VISION) ? CC.t("&aON") : CC.t("&cOFF")));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && sender.hasPermission(getPermission() + ".others"))
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        return Collections.emptyList();
    }

}
