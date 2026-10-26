package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Flags;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.LightningStrike;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.*;

public class LightningCommand extends ICommand implements Listener {

    public LightningCommand() {
        super("lightning", "essentials.lightning", "Strike a lightning bolt!", "/lightning [player] [-f]", "strike");
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // Strikes from this command that shouldn't set blocks or entities on fire
    private final Set<UUID> fireless = new HashSet<>();

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (event.getIgnitingEntity() != null && fireless.contains(event.getIgnitingEntity().getUniqueId()))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustByEntityEvent event) {
        if (fireless.contains(event.getCombuster().getUniqueId()))
            event.setCancelled(true);
    }

    private void strike(Location location, boolean fire) {
        final LightningStrike strike = location.getWorld().strikeLightning(location);
        if (fire) return;
        final UUID uuid = strike.getUniqueId();
        fireless.add(uuid);
        // A strike is gone well within 2 seconds, flashes included
        plugin.getServer().getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                fireless.remove(uuid);
            }
        }, 40);
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final Flags flags = Flags.parse(rawArgs);
        final String[] args = flags.args();
        final boolean fire = flags.has("f", "fire");
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(CC.t("&cOnly players"));
                return;
            }
            final Player player = (Player) sender;
            Location location;
            Entity targetEntity = null;
            for (Entity entity : player.getNearbyEntities(5, 5, 5)) {
                targetEntity = entity;
                break;
            }
            if (targetEntity != null) {
                location = targetEntity.getLocation();
            } else {
                Block target = player.getTargetBlock(null, 32);
                if (target != null) {
                    location = target.getLocation();
                } else {
                    sender.sendMessage(CC.t("&cPlease look something to strike"));
                    return;
                }
            }
            if (location == null) {
                sender.sendMessage(CC.t("&cInvalid location to strike"));
                return;
            }
            strike(location, fire);
        } else {
            final Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null || !RandomUtils.canSee(sender, target)) {
                sender.sendMessage(CC.t("&cInvalid player"));
                return;
            }
            strike(target.getLocation(), fire);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            List<String> names = new ArrayList<>();
            String prefix = args[0].toLowerCase();
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (((Player) sender).canSee(p)) {
                    String n = p.getName();
                    if (n != null && n.toLowerCase().startsWith(prefix))
                        names.add(n);
                }
            }
            return names;
        } else return Collections.emptyList();
    }

}
