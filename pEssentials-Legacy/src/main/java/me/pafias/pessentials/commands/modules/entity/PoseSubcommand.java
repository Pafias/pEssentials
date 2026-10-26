package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

import java.lang.reflect.Method;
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
                player.sendMessage(LCC.t("&cInvalid pose!"));
                return;
            }
        }
        // Pose is 1.14+, and setting one is only in Paper from late 1.19, newer than the API this is built against
        final Method setPose;
        try {
            setPose = Entity.class.getMethod("setPose", Pose.class, boolean.class);
        } catch (NoSuchMethodException ex) {
            player.sendMessage(LCC.t("&cThis server version doesn't support changing entity poses."));
            return;
        }
        try {
            if (pose != null) {
                setPose.invoke(entity, pose, true);
                Reflection.sendActionbar(player, LCC.t("&6Entity pose set to &b" + pose.name()));
            } else {
                setPose.invoke(entity, Pose.STANDING, false);
                Reflection.sendActionbar(player, LCC.t("&6Entity pose reset."));
            }
        } catch (ReflectiveOperationException ex) {
            player.sendMessage(LCC.t("&cFailed to change the pose."));
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        if (args.length != 2) return Collections.emptyList();
        final String arg = args[1].toLowerCase();
        final List<String> list = new ArrayList<>();
        try {
            for (Pose pose : Pose.values()) {
                final String name = pose.name().toLowerCase();
                if (name.startsWith(arg)) {
                    list.add(name);
                }
            }
        } catch (LinkageError ignored) {
            // No poses before 1.14
        }
        return list;
    }

}
