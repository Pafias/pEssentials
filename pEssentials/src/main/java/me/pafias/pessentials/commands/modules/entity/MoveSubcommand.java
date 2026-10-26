package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class MoveSubcommand extends EntitySubcommand {

    public MoveSubcommand() {
        super("[player]", "Toggle fly/move mode for an entity", "move");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("packetevents")) {
            player.sendMessage(CC.t("&cPacketEvents not found! This feature only works with PacketEvents!"));
            return;
        }
        final Entity entity;
        if (args.length >= 2) {
            final Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
            entity = target.getVehicle();
        } else {
            entity = player.getVehicle();
        }
        if (entity == null) {
            player.sendMessage(CC.t("&cNot on an entity!"));
            return;
        }
        final User user = plugin.getSM().getUserManager().getUser(player);
        user.movingEntity = !user.movingEntity;
        entity.setGravity(!user.movingEntity);
        player.sendActionBar(CC.t("&6Entity move: " + (user.movingEntity ? "&aON" : "&cOFF")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? RandomUtils.tabCompletePlayers(player, args[1]) : Collections.emptyList();
    }

}
