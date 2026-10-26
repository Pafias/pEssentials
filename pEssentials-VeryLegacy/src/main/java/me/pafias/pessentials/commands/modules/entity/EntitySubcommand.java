package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.*;

public abstract class EntitySubcommand {

    protected final pEssentials plugin = pEssentials.get();

    private static final int ENTITY_RESOLVE_RANGE = 5;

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

    public List<String> getNames() {
        return names;
    }

    public String getUsage() {
        return usage;
    }

    public String getDescription() {
        return description;
    }

    public abstract void execute(Player player, String label, String[] args);

    public List<String> tabComplete(Player player, String[] args) {
        return Collections.emptyList();
    }

    protected User user(Player player) {
        return plugin.getSM().getUserManager().getUser(player);
    }

    // The selected entity, otherwise the one you're riding, otherwise the closest one
    protected Entity resolveEntity(Player player, boolean ignorePlayers) {
        final Entity selected = getSelected(player);
        if (selected != null && (!ignorePlayers || !(selected instanceof Player)))
            return selected;
        if (player.isInsideVehicle())
            return player.getVehicle();
        return closest(player, ignorePlayers, null);
    }

    // Resolves the entity to act on, telling the player if there is none
    protected Entity requireEntity(Player player, boolean ignorePlayers) {
        final Entity entity = resolveEntity(player, ignorePlayers);
        if (entity == null)
            player.sendMessage(CC.t("&cNo entity found."));
        return entity;
    }

    // The closest entity, skipping the one you're riding and anything stacked on you
    protected Entity closest(Player player, boolean ignorePlayers, Entity exclude) {
        Entity closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Entity e : player.getNearbyEntities(ENTITY_RESOLVE_RANGE, ENTITY_RESOLVE_RANGE, ENTITY_RESOLVE_RANGE)) {
            if (e.equals(exclude) || (ignorePlayers && e instanceof Player) || isInStack(player, e)) continue;
            final double distance = e.getLocation().distanceSquared(player.getLocation());
            if (distance < closestDistance) {
                closest = e;
                closestDistance = distance;
            }
        }
        return closest;
    }

    protected Entity getSelected(Player player) {
        final User user = user(player);
        if (user == null || user.selectedEntity == null) return null;
        for (World world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getUniqueId().equals(user.selectedEntity) && entity.isValid())
                    return entity;
            }
        }
        user.selectedEntity = null;
        return null;
    }

    protected static boolean isInStack(Entity root, Entity entity) {
        for (Entity vehicle = root.getVehicle(); vehicle != null; vehicle = vehicle.getVehicle()) {
            if (vehicle.equals(entity)) return true;
        }
        for (Entity passenger = root.getPassenger(); passenger != null; passenger = passenger.getPassenger()) {
            if (passenger.equals(entity)) return true;
        }
        return false;
    }

    // Entity names are things like "EntityHorse" on this version, so the enum name (horse) works too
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
        final String lower = arg.toLowerCase(Locale.ROOT);
        final List<String> list = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.getName() == null || !type.isSpawnable()) continue;
            final String name = type.name().toLowerCase(Locale.ROOT);
            if (name.startsWith(lower))
                list.add(name);
        }
        return list;
    }

    protected static List<String> filter(Collection<String> options, String arg) {
        final String lower = arg.toLowerCase(Locale.ROOT);
        final List<String> list = new ArrayList<>();
        for (String option : options)
            if (option.startsWith(lower)) list.add(option);
        return list;
    }

    protected static List<String> players(Player player, String arg) {
        final List<String> list = new ArrayList<>();
        for (Player p : pEssentials.get().getServer().getOnlinePlayers()) {
            if (player.canSee(p) && p.getName().toLowerCase(Locale.ROOT).startsWith(arg.toLowerCase(Locale.ROOT)))
                list.add(p.getName());
        }
        return list;
    }

    protected static String format(double value) {
        return String.format("%.2f", value);
    }

    protected static String bool(boolean value) {
        return value ? "&aYES" : "&cNO";
    }

}
