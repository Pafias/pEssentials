package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class SpawnSubcommand extends EntitySubcommand {

    private static final ArgParser PARSER = new ArgParser(Option.flag('d', "detached", "Don't put you on the entity"));

    public SpawnSubcommand() {
        super("[type] " + PARSER.usage(), "Spawns an entity with you on it, or not (-d)", "spawn", "s", "sv");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final EntityType type = parsed.size() > 1 ? EntityType.fromName(parsed.arg(1)) : EntityType.HORSE;
        if (type == null) {
            player.sendMessage(CC.t("&cInvalid entity!"));
            return;
        }
        final Consumer<Entity> setup = entity -> {
            if (entity == null) {
                player.sendMessage(CC.t("&cFailed to spawn entity!"));
                return;
            }
            if (entity instanceof Tameable tameable) {
                tameable.setTamed(true);
                tameable.setOwner(player);
            }
            if (entity instanceof Ageable ageable) {
                ageable.setAdult();
            }
            if (entity instanceof AbstractHorse horse) {
                horse.getInventory().setSaddle(new ItemStack(Material.SADDLE, 1));
            } else if (entity instanceof Steerable steerable) {
                steerable.setSaddle(true);
            }
            if (!parsed.has("detached")) {
                entity.addPassenger(player);
            }
            player.sendActionBar(CC.t("&6Spawned: &b" + entity));
        };
        try {
            player.getWorld().spawnEntity(player.getLocation(), type, CreatureSpawnEvent.SpawnReason.CUSTOM, setup);
        } catch (NoSuchMethodError ex) {
            // Older servers only have this overload with org.bukkit.util.Consumer, so set it up after spawning
            setup.accept(player.getWorld().spawnEntity(player.getLocation(), type, CreatureSpawnEvent.SpawnReason.CUSTOM));
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> index == 1 ? entityTypes(current) : Collections.emptyList());
    }

}
