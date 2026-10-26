package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PoseSubcommand extends EntitySubcommand {

    public PoseSubcommand() {
        super("[pose]", "Set the pose of an entity", "pose");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        Pose pose = null;
        if (args.length >= 2) {
            final String arg = args[1].toLowerCase();
            for (Pose p : Pose.values()) {
                final String name = p.name().toLowerCase();
                if (name.startsWith(arg)) {
                    pose = p;
                    break;
                }
            }
            if (pose == null) {
                player.sendMessage(CC.t("&cInvalid pose!"));
                return;
            }
        }
        try {
            if (pose != null) {
                entity.setPose(pose, true);
                player.sendActionBar(CC.t("&6Entity pose set to &b" + pose.name()));
            } else {
                entity.setPose(Pose.STANDING, false);
                player.sendActionBar(CC.t("&6Entity pose reset."));
            }
        } catch (NoSuchMethodError ex) {
            // Entity#setPose was added in 1.19
            player.sendMessage(CC.t("&cThis server version doesn't support changing entity poses."));
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        if (args.length != 2) return Collections.emptyList();
        final String arg = args[1].toLowerCase();
        final List<String> list = new ArrayList<>();
        for (Pose pose : Pose.values()) {
            final String name = pose.name().toLowerCase();
            if (name.startsWith(arg)) {
                list.add(name);
            }
        }
        return list;
    }

}
