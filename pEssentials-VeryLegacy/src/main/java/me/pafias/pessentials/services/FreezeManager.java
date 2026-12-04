package me.pafias.pessentials.services;

import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.JoinReminder;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class FreezeManager implements Listener {

    private final pEssentials plugin;

    public FreezeManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private final Set<UUID> frozen = new HashSet<>();
    // Players we let fly so they don't get kicked for floating, as opposed to ones who could already
    private final Set<UUID> grantedFlight = new HashSet<>();

    public Set<UUID> getFrozenUsers() {
        return frozen;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!frozen.contains(event.getPlayer().getUniqueId())) return;
        if (event.getTo().getBlockX() != event.getFrom().getBlockX()
                || event.getTo().getBlockY() != event.getFrom().getBlockY()
                || event.getTo().getBlockZ() != event.getFrom().getBlockZ()) {
            event.setTo(event.getFrom());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        final Player victim = (Player) event.getEntity();
        final Player attacker = getAttacker(event.getDamager());
        if (attacker == null || attacker == victim) return;
        if (frozen.contains(attacker.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage(CC.t("&cYou can't attack while frozen."));
        } else if (frozen.contains(victim.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage(CC.t("&cYou can't attack a frozen player."));
        }
    }

    private static Player getAttacker(Entity damager) {
        if (damager instanceof Player) return (Player) damager;
        if (damager instanceof Projectile) {
            final Object shooter = ((Projectile) damager).getShooter();
            if (shooter instanceof Player) return (Player) shooter;
        }
        return null;
    }

    // LOW, before Redis restores a freeze at NORMAL, so whoever is frozen gets one reminder either way
    @EventHandler(priority = EventPriority.LOW)
    public void onJoin(PlayerJoinEvent event) {
        if (frozen.contains(event.getPlayer().getUniqueId())) {
            JoinReminder.send(event.getPlayer(), CC.t("&cYou are still frozen. Do not log out."));
            applyFlight(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        if (frozen.contains(event.getPlayer().getUniqueId())) {
            plugin.getServer().broadcastMessage(CC.tf("&d&l%s &c&llogged out while frozen.", event.getPlayer().getName()));
            // Flight is saved with the player, so it'd stick if they logged out frozen
            removeFlight(event.getPlayer());
        }
    }

    public void applyFrozen(Player player) {
        frozen.add(player.getUniqueId());
        applyFlight(player);
    }

    public void removeFrozen(Player player) {
        frozen.remove(player.getUniqueId());
        removeFlight(player);
    }

    // Frozen players can be stuck in the air, which would otherwise get them kicked for flying
    private void applyFlight(Player player) {
        if (player.getAllowFlight()) return;
        grantedFlight.add(player.getUniqueId());
        player.setAllowFlight(true);
    }

    private void removeFlight(Player player) {
        // Also stops them flying, so they drop if they were in the air
        if (grantedFlight.remove(player.getUniqueId()))
            player.setAllowFlight(false);
    }

    public void shutdown() {
        // Only takes back the flight, they stay frozen as far as Redis is concerned
        // No lookup by UUID on 1.6
        for (final Player player : plugin.getServer().getOnlinePlayers())
            removeFlight(player);
    }

}
