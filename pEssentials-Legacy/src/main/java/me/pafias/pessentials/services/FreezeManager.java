package me.pafias.pessentials.services;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.JoinReminder;
import me.pafias.putils.LCC;
import me.pafias.putils.builders.LegacyItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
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
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class FreezeManager implements Listener {

    private final pEssentials plugin;

    public FreezeManager(pEssentials plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private final Set<UUID> frozen = new HashSet<>();
    private final Map<UUID, ItemStack> helmetCache = new HashMap<>();
    // Players we let fly so they don't get kicked for floating, as opposed to ones who could already
    private final Set<UUID> grantedFlight = new HashSet<>();

    public Set<UUID> getFrozenUsers() {
        return frozen;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        final Location from = event.getFrom();
        final Location to = event.getTo();
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;
        if (!frozen.contains(event.getPlayer().getUniqueId())) return;
        event.setTo(from);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        final Player victim = (Player) event.getEntity();
        final Player attacker = getAttacker(event.getDamager());
        if (attacker == null || attacker == victim) return;
        if (frozen.contains(attacker.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage(LCC.t("&cYou can't attack while frozen."));
        } else if (frozen.contains(victim.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage(LCC.t("&cYou can't attack a frozen player."));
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

    // NORMAL, after the user is created at LOW
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!frozen.contains(event.getPlayer().getUniqueId())) return;
        final User user = plugin.getSM().getUserManager().getUser(event.getPlayer());
        // Already frozen again if Redis restored them first
        if (user == null || user.getFreezeTask() != null) return;
        user.setFrozen(true);
        JoinReminder.send(event.getPlayer(), LCC.t("&cYou are still frozen. Do not log out."));
    }

    // NORMAL, as the user is removed at HIGH
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        final User user = plugin.getSM().getUserManager().getUser(event.getPlayer());
        if (user == null) return;

        if (user.getFreezeTask() != null)
            user.getFreezeTask().cancel();
        if (frozen.contains(user.getUUID())) {
            plugin.getServer().broadcastMessage(LCC.tf("&d&l%s &c&llogged out while frozen.", user.getName()));
            // Give their real helmet back before they're saved, the ice goes back on if they're frozen again when they rejoin
            removeHelmet(event.getPlayer());
            // Flight is saved with the player, so it'd stick if they logged out frozen
            removeFlight(event.getPlayer());
        }
    }

    public void applyFrozen(Player player) {
        frozen.add(player.getUniqueId());
        applyHelmet(player);
        applyFlight(player);
    }

    public void removeFrozen(Player player) {
        frozen.remove(player.getUniqueId());
        removeHelmet(player);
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

    private static final ItemStack ICE = createIce();

    private static ItemStack createIce() {
        final LegacyItemBuilder builder = new LegacyItemBuilder(Material.ICE).setName(LCC.t("&cFrozen"));
        // Curse of binding is 1.11+
        final Enchantment binding = Enchantment.getByName("BINDING_CURSE");
        if (binding != null)
            builder.addEnchant(binding, 1);
        return builder.build();
    }

    private void applyHelmet(Player player) {
        final ItemStack current = player.getInventory().getHelmet();
        // Already wearing the ice, so their real helmet is either cached already or gone. Caching the ice would put it right back on unfreeze
        if (current != null && current.equals(ICE)) return;
        helmetCache.put(player.getUniqueId(), current);
        player.getInventory().setHelmet(ICE);
    }

    private void removeHelmet(Player player) {
        final ItemStack current = player.getInventory().getHelmet();

        if (current != null && current.equals(ICE)) {
            // Null when they had no helmet, which takes the ice off
            player.getInventory().setHelmet(helmetCache.remove(player.getUniqueId()));
        }
    }

    public void shutdown() {
        // A copy, as removeFrozen removes players from the set
        for (final UUID uuid : new HashSet<>(frozen)) {
            final Player player = Bukkit.getPlayer(uuid);
            if (player != null)
                removeFrozen(player);
        }
    }

}
