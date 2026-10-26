package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import me.pafias.putils.Tasks;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class TeleportSubcommand extends EntitySubcommand {

    public TeleportSubcommand() {
        super("<player>", "Teleport together with your entity to someone", "tp", "teleport");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (args.length < 2) {
            player.sendMessage(CC.t("&c/" + label + " " + args[0] + " <player>"));
            return;
        }
        final Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(CC.t("&cPlayer not found!"));
            return;
        }
        final Entity entity = player.getVehicle();
        if (entity == null) {
            player.sendMessage(CC.t("&cYou are not on an entity!"));
            return;
        }
        // Entities with passengers can't be teleported, so take them off and put them back on afterwards
        final List<Entity> riding = new ArrayList<>(entity.getPassengers());
        entity.eject();
        final Location location = target.getLocation();
        entity.teleportAsync(location).thenAccept(success -> {
            if (!success) {
                riding.forEach(entity::addPassenger);
                player.sendMessage(CC.t("&cFailed to teleport."));
                return;
            }
            CompletableFuture.allOf(riding.stream().map(e -> e.teleportAsync(location)).toArray(CompletableFuture[]::new))
                    .thenRun(() -> Tasks.runLaterSync(2, () -> riding.forEach(entity::addPassenger)));
        });
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.emptyList();
    }

}
