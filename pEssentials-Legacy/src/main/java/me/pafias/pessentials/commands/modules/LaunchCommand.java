package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.events.PlayerLaunchedEvent;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class LaunchCommand extends ICommand {

    private static final List<String> DIRECTIONS = Arrays.asList("forwards", "backwards", "left", "right", "random");

    public LaunchCommand() {
        super("launch", "essentials.launch", "Launch someone into the air or fling them in a direction", "/launch <player> [strength] [forwards|backwards|left|right|random]");
    }

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(LCC.tf("&c/%s <player> [strength] [forwards|backwards|left|right|random]", label));
            return;
        }
        final Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
            sender.sendMessage(LCC.t("&cPlayer not found!"));
            return;
        }
        double height = 1.5;
        String direction = null;
        for (int i = 1; i < args.length && i <= 2; i++) {
            final String arg = args[i].toLowerCase(Locale.ROOT);
            if (DIRECTIONS.contains(arg)) {
                direction = arg;
                continue;
            }
            try {
                height = Double.parseDouble(arg);
            } catch (NumberFormatException ex) {
                sender.sendMessage(LCC.t("&cInvalid number or direction."));
                return;
            }
        }
        final Vector velocity;
        if (direction == null)
            velocity = new Vector(0, height, 0);
        else {
            // Horizontal direction the target is facing, ignoring pitch
            final Vector forward = target.getLocation().getDirection().setY(0);
            if (forward.lengthSquared() == 0)
                forward.setZ(1);
            forward.normalize();
            final Vector horizontal;
            switch (direction) {
                case "backwards":
                    horizontal = forward.multiply(-1);
                    break;
                case "left":
                    horizontal = forward.crossProduct(new Vector(0, 1, 0)).multiply(-1);
                    break;
                case "right":
                    horizontal = forward.crossProduct(new Vector(0, 1, 0));
                    break;
                case "random":
                    // Vector#rotateAroundY is 1.14+
                    final double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
                    horizontal = new Vector(Math.cos(angle), 0, Math.sin(angle));
                    break;
                default:
                    horizontal = forward;
            }
            // Small upward bump so ground friction doesn't kill the fling
            velocity = horizontal.multiply(height).setY(0.4);
        }
        target.setVelocity(target.getVelocity().add(velocity));
        plugin.getServer().getPluginManager().callEvent(new PlayerLaunchedEvent(sender, target, height, direction, velocity));
        if (direction == null)
            sender.sendMessage(LCC.tf("&aLaunched &d%s", target.getName()));
        else
            sender.sendMessage(LCC.tf("&aFlung &d%s &a%s", target.getName(), direction));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        else if (args.length == 2 || args.length == 3)
            return DIRECTIONS.stream().filter(d -> d.startsWith(args[args.length - 1].toLowerCase(Locale.ROOT))).collect(Collectors.toList());
        else return Collections.emptyList();
    }

}
