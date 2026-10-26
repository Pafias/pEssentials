package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.RayTraceResult;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import java.util.stream.Collectors;

public class ArmorstandCommand extends ICommand {

    public ArmorstandCommand() {
        super("armorstand", "essentials.armorstand", "ArmorStand manipulation", "/armorstand [subcommand]", "as");
    }

    private static final int ARMORSTAND_RESOLVE_RANGE = 5;

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players."));
            return;
        }
        final Player player = (Player) sender;
        if (args.length == 0) {
            help(sender, label);
            return;
        }
        switch (args[0].toLowerCase()) {
            case "spawn":
            case "s":
                handleSpawn(player);
                break;
            case "arms":
                handleArms(player);
                break;
            case "plate":
            case "baseplate":
                handlePlate(player);
                break;
            case "size":
                handleSize(player);
                break;
            case "marker":
                handleMarker(player);
                break;
            case "mainhand":
            case "setmainhand":
                handleMainHand(player);
                break;
            case "offhand":
            case "setoffhand":
                handleOffHand(player);
                break;
            case "pose":
            case "setpose":
                handlePose(player, label, args);
                break;
            default:
                help(sender, label);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            final String arg = args[0].toLowerCase();
            return Stream.of("spawn", "arms", "plate", "size", "marker", "mainhand", "offhand", "pose")
                    .filter(s -> s.toLowerCase().contains(arg))
                    .collect(Collectors.toList());
        } else if (args.length > 1 && isAny(args[0], "setpose", "pose")) {
            if (args.length == 2) {
                final String arg = args[1].toLowerCase();
                return Stream.of("head", "body", "Larm", "Rarm", "Lleg", "Rleg")
                        .filter(s -> s.toLowerCase().startsWith(arg))
                        .collect(Collectors.toList());
            }
            if (args.length > 5)
                return Collections.emptyList();
            String[] angles = new String[]{"0", "0", "0"};
            for (int i = 2; i <= 4; i++) {
                if (args.length > i) {
                    String arg = args[i].trim().isEmpty() ? "0" : args[i];
                    try {
                        Double.parseDouble(arg);
                        angles[i - 2] = arg;
                    } catch (NumberFormatException ex) {
                        return Collections.singletonList(LCC.t("&cInvalid angle value: " + arg));
                    }
                }
            }
            return Collections.singletonList(String.join(" ", angles));
        } else return Collections.emptyList();
    }

    private boolean isAny(String value, String... options) {
        for (String option : options) {
            if (option.equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private void help(CommandSender sender, String label) {
        sender.sendMessage(LCC.t("&2/" + label + " spawn &7- Spawn an armorstand"));
        sender.sendMessage(LCC.t("&2/" + label + " arms &7- Toggle armorstand arms"));
        sender.sendMessage(LCC.t("&2/" + label + " plate &7- Toggle armorstand baseplate"));
        sender.sendMessage(LCC.t("&2/" + label + " size &7- Toggle armorstand size"));
        sender.sendMessage(LCC.t("&2/" + label + " marker &7- Toggle armorstand collision box size"));
        sender.sendMessage(LCC.t("&2/" + label + " mainhand &7- Set the armorstand main hand item"));
        sender.sendMessage(LCC.t("&2/" + label + " offhand &7- Set the armorstand off-hand item"));
        sender.sendMessage(LCC.t("&2/" + label + " pose <body part> <xyz> &7- Set the armorstand pose"));
        sender.sendMessage(LCC.t("&7&oFor more (general) commands, check the /e command"));
    }

    private ArmorStand resolveArmorstand(Player player) {
        if (player.isInsideVehicle() && player.getVehicle() instanceof ArmorStand)
            return (ArmorStand) player.getVehicle();

        try {
            final Location eye = player.getEyeLocation();
            final RayTraceResult raytrace = player.getWorld().rayTraceEntities(eye, eye.getDirection(), ARMORSTAND_RESOLVE_RANGE, e -> e instanceof ArmorStand);
            if (raytrace != null && raytrace.getHitEntity() instanceof ArmorStand)
                return (ArmorStand) raytrace.getHitEntity();
        } catch (LinkageError ex) {
            // Ray tracing is 1.13+, so older servers just get the closest one
        }

        for (Entity nearby : player.getNearbyEntities(ARMORSTAND_RESOLVE_RANGE, ARMORSTAND_RESOLVE_RANGE, ARMORSTAND_RESOLVE_RANGE)) {
            if (!(nearby instanceof ArmorStand))
                continue;
            final ArmorStand as = (ArmorStand) nearby;
            return as;
        }

        return null;
    }

    private void handleSpawn(Player player) {
        player.getLocation().getWorld().spawnEntity(player.getLocation(), EntityType.ARMOR_STAND);
        Reflection.sendActionbar(player, LCC.t("&aArmorStand spawned."));
    }

    private void handleArms(Player player) {
        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }
        as.setArms(!as.hasArms());
        Reflection.sendActionbar(player, LCC.t("&6ArmorStand arms: " + (as.hasArms() ? "&aON" : "&cOFF")));
    }

    private void handlePlate(Player player) {
        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }
        as.setBasePlate(!as.hasBasePlate());
        Reflection.sendActionbar(player, LCC.t("&6ArmorStand baseplate: " + (as.hasBasePlate() ? "&aON" : "&cOFF")));
    }

    private void handleSize(Player player) {
        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }
        as.setSmall(!as.isSmall());
        Reflection.sendActionbar(player, LCC.t("&6ArmorStand size: " + (as.isSmall() ? "&bsmall" : "&bnormal")));
    }

    private void handleMarker(Player player) {
        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }
        as.setMarker(!as.isMarker());
        Reflection.sendActionbar(player, LCC.t("&6ArmorStand collision box size: " + (as.isMarker() ? "&bsmall" : "&bnormal")));
    }

    private void handleMainHand(Player player) {
        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }

        try {
            as.getEquipment().setItemInMainHand(player.getInventory().getItemInMainHand());
        } catch (LinkageError ex) {
            // Main/off hand are 1.9+
            as.getEquipment().setItemInHand(player.getItemInHand());
        }
        Reflection.sendActionbar(player, LCC.t("&aArmorStand main hand item set."));
    }

    private void handleOffHand(Player player) {
        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }

        try {
            as.getEquipment().setItemInOffHand(player.getInventory().getItemInMainHand());
        } catch (LinkageError ex) {
            player.sendMessage(LCC.t("&cThis server version doesn't have an off hand."));
            return;
        }
        Reflection.sendActionbar(player, LCC.t("&aArmorStand off-hand item set."));
    }

    private void handlePose(Player player, String label, String[] args) {
        if (args.length < 5) {
            player.sendMessage(LCC.t("&c/" + label + " " + args[0] + " <head/body/Larm/Rarm/Lleg/Rleg> <x> <y> <z>"));
            return;
        }

        double x, y, z;
        try {
            x = Double.parseDouble(args[2]);
            y = Double.parseDouble(args[3]);
            z = Double.parseDouble(args[4]);
        } catch (NumberFormatException ex) {
            player.sendMessage(LCC.t("&cInvalid angle values."));
            return;
        }

        final ArmorStand as = resolveArmorstand(player);
        if (as == null) {
            player.sendMessage(LCC.t("&cNo armorstand found."));
            return;
        }

        final EulerAngle angle = new EulerAngle(Math.toRadians(x), Math.toRadians(y), Math.toRadians(z));
        switch (args[1].toLowerCase()) {
            case "head":
                as.setHeadPose(angle);
                break;
            case "body":
                as.setBodyPose(angle);
                break;
            case "larm":
                as.setLeftArmPose(angle);
                break;
            case "rarm":
                as.setRightArmPose(angle);
                break;
            case "lleg":
                as.setLeftLegPose(angle);
                break;
            case "rleg":
                as.setRightLegPose(angle);
                break;
            default:
                player.sendMessage(LCC.t("&cInvalid pose part. Use head/body/Larm/Rarm/Lleg/Rleg."));
                return;
        }

        Reflection.sendActionbar(player, LCC.t("&aPose changed."));
    }

}
