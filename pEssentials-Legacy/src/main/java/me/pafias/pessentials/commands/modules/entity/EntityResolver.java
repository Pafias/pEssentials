package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;

import java.util.*;
import java.util.function.Predicate;

public final class EntityResolver {

    private static final int ENTITY_RESOLVE_RANGE = 5;

    private EntityResolver() {
    }

    public static Entity getSelected(Player player) {
        final pEssentials plugin = pEssentials.get();
        final User user = plugin.getSM().getUserManager().getUser(player);
        if (user == null || user.selectedEntity == null) return null;
        final Entity entity = getEntity(user.selectedEntity);
        if (entity == null || !entity.isValid()) {
            user.selectedEntity = null;
            return null;
        }
        return entity;
    }

    public static Entity resolveEntity(Player player, boolean ignorePlayers) {
        final Entity selected = getSelected(player);
        if (selected != null && (!ignorePlayers || !(selected instanceof Player)))
            return selected;

        if (player.isInsideVehicle())
            return player.getVehicle();

        return lookupEntity(player, ignorePlayers, e -> true);
    }

    // Like resolveEntity, but never returns your own vehicle or anything stacked on you
    public static Entity resolveOutsideStack(Player player, boolean ignorePlayers) {
        final Entity selected = getSelected(player);
        if (selected != null && (!ignorePlayers || !(selected instanceof Player)) && !isInStack(player, selected))
            return selected;

        return lookupEntity(player, ignorePlayers, e -> !isInStack(player, e));
    }

    public static Entity lookupEntity(Player player, boolean ignorePlayers, Predicate<Entity> filter) {
        final Predicate<Entity> predicate = e -> !e.equals(player) && (!ignorePlayers || !(e instanceof Player)) && filter.test(e);

        try {
            final Location eye = player.getEyeLocation();
            final RayTraceResult raytrace = player.getWorld().rayTraceEntities(eye, eye.getDirection(), ENTITY_RESOLVE_RANGE, predicate);
            if (raytrace != null && raytrace.getHitEntity() != null)
                return raytrace.getHitEntity();
        } catch (LinkageError ex) {
            // Ray tracing is 1.13+, so older servers just get the closest entity
        }

        final Location location = player.getLocation();
        return player.getNearbyEntities(ENTITY_RESOLVE_RANGE, ENTITY_RESOLVE_RANGE, ENTITY_RESOLVE_RANGE).stream()
                .filter(predicate)
                .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(location)))
                .orElse(null);
    }

    public static boolean isInStack(Entity root, Entity entity) {
        for (Entity vehicle = root.getVehicle(); vehicle != null; vehicle = vehicle.getVehicle()) {
            if (vehicle.equals(entity)) return true;
        }
        return isPassengerOf(root, entity);
    }

    private static boolean isPassengerOf(Entity vehicle, Entity entity) {
        for (Entity passenger : passengers(vehicle)) {
            if (passenger.equals(entity) || isPassengerOf(passenger, entity)) return true;
        }
        return false;
    }

    // Entity#getPassengers is 1.11+, before that an entity had a single passenger
    public static List<Entity> passengers(Entity vehicle) {
        try {
            return vehicle.getPassengers();
        } catch (LinkageError ex) {
            final Entity passenger = vehicle.getPassenger();
            return passenger == null ? Collections.emptyList() : Collections.singletonList(passenger);
        }
    }

    // Server#getEntity is 1.12+
    public static Entity getEntity(UUID uuid) {
        try {
            return pEssentials.get().getServer().getEntity(uuid);
        } catch (LinkageError ex) {
            for (World world : pEssentials.get().getServer().getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    if (entity.getUniqueId().equals(uuid)) return entity;
                }
            }
            return null;
        }
    }

    // Attributes are 1.9+, and the enum names have a GENERIC_ prefix there
    public static AttributeInstance getAttribute(LivingEntity entity, String key) {
        try {
            return entity.getAttribute(Attribute.valueOf("GENERIC_" + key.toUpperCase(Locale.ROOT)));
        } catch (Throwable ex) {
            return null;
        }
    }

}
