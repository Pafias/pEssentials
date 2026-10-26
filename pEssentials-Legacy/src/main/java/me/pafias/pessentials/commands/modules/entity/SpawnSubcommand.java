package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Material;
import org.bukkit.entity.*;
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
        final EntityType type = parsed.size() > 1 ? parseType(parsed.arg(1)) : EntityType.HORSE;
        if (type == null) {
            player.sendMessage(LCC.t("&cInvalid entity!"));
            return;
        }
        final Consumer<Entity> setup = entity -> {
            if (entity == null) {
                player.sendMessage(LCC.t("&cFailed to spawn entity!"));
                return;
            }
            if (entity instanceof Tameable) {
                final Tameable tameable = (Tameable) entity;
                tameable.setTamed(true);
                tameable.setOwner(player);
            }
            if (entity instanceof Ageable) {
                final Ageable ageable = (Ageable) entity;
                ageable.setAdult();
            }
            if (entity instanceof Horse) {
                ((Horse) entity).getInventory().setSaddle(new ItemStack(Material.SADDLE, 1));
            } else if (entity instanceof Pig) {
                ((Pig) entity).setSaddle(true);
            } else {
                try {
                    if (entity instanceof AbstractHorse)
                        ((AbstractHorse) entity).getInventory().setSaddle(new ItemStack(Material.SADDLE, 1));
                } catch (NoClassDefFoundError ignored) {
                    // AbstractHorse is 1.11+
                }
            }
            if (!parsed.has("detached")) {
                mount(entity, player);
            }
            Reflection.sendActionbar(player, LCC.t("&6Spawned: &b" + entity));
        };
        // The overloads that set the entity up before it's added to the world are 1.13+
        setup.accept(player.getWorld().spawnEntity(player.getLocation(), type));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> index == 1 ? entityTypes(current) : Collections.emptyList());
    }

}
