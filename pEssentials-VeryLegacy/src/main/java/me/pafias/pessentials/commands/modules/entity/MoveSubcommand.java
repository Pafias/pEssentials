package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Flags;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.entity.*;

import java.util.*;

public class MoveSubcommand extends EntitySubcommand {

    // move and fly work the same, they're just handled by different packet listeners
    private final boolean fly;

    public MoveSubcommand(boolean fly) {
        super("[player]", fly ? "Toggle fly mode for the entity you're (or someone is) on" : "Toggle move mode for the entity you're (or someone is) on", fly ? "fly" : "move");
        this.fly = fly;
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("ProtocolLib")) {
            player.sendMessage(CC.t("&cProtocolLib not found! This feature only works with ProtocolLib!"));
            return;
        }
        // The rider steers, so it's their mode that's toggled
        final Player rider;
        if (args.length >= 2) {
            rider = plugin.getServer().getPlayer(args[1]);
            if (rider == null || !player.canSee(rider)) {
                player.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
        } else
            rider = player;
        if (rider.getVehicle() == null) {
            player.sendMessage(CC.t(rider == player ? "&cYou're not on an entity!" : "&c" + rider.getName() + " isn't on an entity!"));
            return;
        }
        final boolean enabled;
        if (fly)
            enabled = user(rider).flyingEntity = !user(rider).flyingEntity;
        else
            enabled = user(rider).movingEntity = !user(rider).movingEntity;
        Reflection.sendActionbar(player, CC.t("&6Entity " + getName() + (rider == player ? "" : " for &d" + rider.getName() + "&6") + ": " + (enabled ? "&aON" : "&cOFF")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? players(player, args[1]) : Collections.<String>emptyList();
    }

}
