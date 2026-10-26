package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class SpeedCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('s', "silent", "Don't notify the target"));

    public SpeedCommand() {
        super("speed", "essentials.speed", "Change walk/fly speed", "/speed <multiplier>/reset [player] [-s]");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean silent = parsed.has("silent");
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            sender.sendMessage(LCC.t("&6Currently, your walking speed is &7" + player.getWalkSpeed() + " &6and your flying speed is &7" + player.getFlySpeed()));
            sender.sendMessage(LCC.t("&6Use /speed <speed> to change it"));
        } else if (args.length == 1) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players!"));
                return;
            }
            final Player player = (Player) sender;
            final boolean flying = player.isFlying();
            float speed;
            if (args[0].equalsIgnoreCase("reset"))
                speed = 1;
            else
                speed = getMoveSpeed(args[0]);
            if (flying) {
                player.setFlySpeed(getRealMoveSpeed(speed, flying));
                player.sendMessage(LCC.t("&6Your fly speed multiplier is now &7" + speed));
            } else {
                player.setWalkSpeed(getRealMoveSpeed(speed, flying));
                player.sendMessage(LCC.t("&6Your walk speed multiplier is now &7" + speed));
            }
        } else {
            if (sender.hasPermission(getPermission() + ".others")) {
                final Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                    sender.sendMessage(LCC.t("&cPlayer not found!"));
                    return;
                }
                final boolean flying = target.isFlying();
                float speed;
                if (args[0].equalsIgnoreCase("reset"))
                    speed = 1;
                else
                    speed = getMoveSpeed(args[0]);
                if (flying) {
                    target.setFlySpeed(getRealMoveSpeed(speed, flying));
                    if(!silent)
                        target.sendMessage(LCC.t("&6Your fly speed multiplier is now &7" + speed));
                    sender.sendMessage(LCC.t("&6Changed players' fly speed multiplier to &7" + speed));
                } else {
                    target.setWalkSpeed(getRealMoveSpeed(speed, flying));
                    if(!silent)
                        target.sendMessage(LCC.t("&6Your walk speed multiplier is now &7" + speed));
                    sender.sendMessage(LCC.t("&6Changed players' walk speed multiplier to &7" + speed));
                }
            }
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 1 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }

    private float getMoveSpeed(final String moveSpeed) {
        float userSpeed = 1;
        try {
            userSpeed = Float.parseFloat(moveSpeed);
            if (userSpeed > 10f) {
                userSpeed = 10f;
            } else if (userSpeed < 0.0001f) {
                userSpeed = 0.0001f;
            }
        } catch (NumberFormatException e) {

        }
        return userSpeed;
    }

    private float getRealMoveSpeed(final float userSpeed, final boolean isFly) {
        final float defaultSpeed = isFly ? 0.1f : 0.2f;
        float maxSpeed = 1f;
        if (userSpeed < 1f) {
            return defaultSpeed * userSpeed;
        } else {
            float ratio = ((userSpeed - 1) / 9) * (maxSpeed - defaultSpeed);
            return ratio + defaultSpeed;
        }
    }

}
