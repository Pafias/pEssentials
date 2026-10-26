package me.pafias.pessentials.commands.modules.entity;

import lombok.Getter;
import me.pafias.pessentials.pEssentials;
import me.pafias.putils.LCC;
import org.bukkit.entity.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Getter
public abstract class EntitySubcommand {

    protected final pEssentials plugin = pEssentials.get();

    private final List<String> names;
    private final String usage;
    private final String description;

    protected EntitySubcommand(String usage, String description, String... names) {
        this.usage = usage;
        this.description = description;
        this.names = Collections.unmodifiableList(Arrays.asList(names));
    }

    public String getName() {
        return names.get(0);
    }

    public abstract void execute(Player player, String label, String[] args);

    public List<String> tabComplete(Player player, String[] args) {
        return Collections.emptyList();
    }

    // Resolves the entity to act on, telling the player if there is none
    protected Entity requireEntity(Player player, boolean ignorePlayers) {
        final Entity entity = EntityResolver.resolveEntity(player, ignorePlayers);
        if (entity == null) {
            player.sendMessage(LCC.t("&cNo entity found."));
        }
        return entity;
    }

    protected static List<String> filter(Collection<String> options, String arg) {
        final String lower = arg.toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.startsWith(lower)).collect(Collectors.toList());
    }

    // Entity names were things like "EntityHorse" before 1.13, so the enum name (horse) works too
    protected static EntityType parseType(String arg) {
        final EntityType byName = EntityType.fromName(arg);
        if (byName != null) return byName;
        try {
            return EntityType.valueOf(arg.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    protected static List<String> entityTypes(String arg) {
        final String lower = arg.toLowerCase();
        final List<String> list = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.getName() == null || !type.isSpawnable()) continue;
            final String name = type.name().toLowerCase();
            if (name.startsWith(lower)) {
                list.add(name);
            }
        }
        return list;
    }

    // Entity#addPassenger and #getPassengers are 1.11+, before that an entity had a single passenger
    protected static void mount(Entity vehicle, Entity passenger) {
        try {
            vehicle.addPassenger(passenger);
        } catch (LinkageError ex) {
            vehicle.setPassenger(passenger);
        }
    }

    protected static List<Entity> passengers(Entity vehicle) {
        return EntityResolver.passengers(vehicle);
    }

    // Mob is 1.13+, before that the closest thing is Creature plus the few mobs that aren't one
    protected static boolean isMob(Entity entity) {
        try {
            return entity instanceof Mob;
        } catch (NoClassDefFoundError ex) {
            return entity instanceof Creature || entity instanceof Slime || entity instanceof Ghast || entity instanceof EnderDragon;
        }
    }

    protected static String format(double value) {
        return String.format("%.2f", value);
    }

    protected static String bool(boolean value) {
        return value ? "&aYES" : "&cNO";
    }

}
