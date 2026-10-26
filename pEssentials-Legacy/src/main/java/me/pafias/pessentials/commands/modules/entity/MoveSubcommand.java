package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class MoveSubcommand extends EntitySubcommand {

    // move and fly work the same, they're just handled by different packet listeners
    private final boolean fly;

    public MoveSubcommand(boolean fly) {
        super("[player]", fly ? "Toggle fly mode for the entity you're (or someone is) on" : "Toggle move mode for the entity you're (or someone is) on", fly ? "fly" : "move");
        this.fly = fly;
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("packetevents")
                && !plugin.getServer().getPluginManager().isPluginEnabled("ProtocolLib")) {
            player.sendMessage(LCC.t("&cThis feature only works with PacketEvents or ProtocolLib!"));
            return;
        }
        // The rider steers, so it's their mode that's toggled
        final Player rider;
        if (args.length >= 2) {
            rider = plugin.getServer().getPlayer(args[1]);
            if (rider == null || !player.canSee(rider)) {
                player.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
        } else
            rider = player;
        final Entity entity = rider.getVehicle();
        if (entity == null) {
            player.sendMessage(LCC.t(rider == player ? "&cYou're not on an entity!" : "&c" + rider.getName() + " isn't on an entity!"));
            return;
        }
        final User user = plugin.getSM().getUserManager().getUser(rider);
        final boolean enabled;
        if (fly)
            enabled = user.flyingEntity = !user.flyingEntity;
        else
            enabled = user.movingEntity = !user.movingEntity;
        try {
            entity.setGravity(!enabled);
            entity.setInvulnerable(enabled);
        } catch (LinkageError ignored) {
            // Gravity is 1.10+, invulnerability 1.9+
        }
        Reflection.sendActionbar(player, LCC.t("&6Entity " + getName() + (rider == player ? "" : " for &d" + rider.getName() + "&6") + ": " + (enabled ? "&aON" : "&cOFF")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.<String>emptyList();
    }

}
