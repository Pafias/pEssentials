package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;

import java.util.*;

public class LightningCommand extends ICommand implements Listener {

    private static final ArgParser PARSER = new ArgParser(Option.flag('f', "fire", "Let the lightning set things on fire"));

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

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        final boolean fire = parsed.has("fire");
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(LCC.t("&cOnly players"));
                return;
            }
            final Player player = (Player) sender;
            Location location;
            final Entity targetEntity = getTargetEntity(player);
            if (targetEntity != null) {
                location = targetEntity.getLocation();
            } else {
                // getTargetBlock(int) is Paper 1.13+, the Set<Material> one has always been there
                Block target = player.getTargetBlock((Set<Material>) null, 32);
                if (target != null && target.getType() != Material.AIR) {
                    location = target.getLocation();
                } else {
                    sender.sendMessage(LCC.t("&cPlease look something to strike"));
                    return;
                }
            }
            if (location == null) {
                sender.sendMessage(LCC.t("&cInvalid location to strike"));
                return;
            }
            strike(location, fire);
        } else {
            final Player target = plugin.getServer().getPlayer(args[0]);
            if (target == null || (sender instanceof Player && !((Player) sender).canSee(target))) {
                sender.sendMessage(LCC.t("&cInvalid player"));
                return;
            }
            strike(target.getLocation(), fire);
        }
    }

    private Entity getTargetEntity(Player player) {
        try {
            return player.getTargetEntity(32);
        } catch (LinkageError ex) {
            // Paper 1.13+ only
            return null;
        }
    }

    private void strike(Location location, boolean fire) {
        final LightningStrike strike = location.getWorld().strikeLightning(location);
        if (fire) return;
        final UUID uuid = strike.getUniqueId();
        fireless.add(uuid);
        // A strike is gone well within 2 seconds, flashes included
        Tasks.runLaterSync(40, () -> fireless.remove(uuid));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> index == 0 ? RandomUtils.tabCompletePlayers(sender, current) : Collections.emptyList());
    }

}
