package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class EquipSubcommand extends EntitySubcommand {

    private static final List<String> EQUIPMENT_SLOTS = Arrays.asList("hand", "offhand", "head", "chest", "legs", "feet", "body", "saddle");

    public EquipSubcommand() {
        super("[slot]", "Put the item in your hand on an entity", "equip");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        final EntityEquipment equipment = entity instanceof LivingEntity ? ((LivingEntity) entity).getEquipment() : null;
        if (equipment == null) {
            player.sendMessage(LCC.t("&cThis (type of) entity cannot hold equipment."));
            return;
        }
        final ItemStack item = itemInHand(player).clone();
        final EquipmentSlot slot;
        if (args.length >= 2) {
            slot = parseSlot(args[1]);
            if (slot == null) {
                player.sendMessage(LCC.t("&cInvalid slot! &7(" + String.join(", ", EQUIPMENT_SLOTS) + ")"));
                return;
            }
        } else {
            slot = defaultSlot(item);
        }
        try {
            setSlot(equipment, slot, item, isMob(entity));
        } catch (IllegalArgumentException ex) {
            player.sendMessage(LCC.t("&cThis (type of) entity can't use that slot."));
            return;
        }
        Reflection.sendActionbar(player, LCC.t(item.getType() == Material.AIR
                ? "&6Cleared entity slot &b" + slot.name().toLowerCase()
                : "&6Equipped &b" + item.getType().name().toLowerCase() + " &6in slot &b" + slot.name().toLowerCase()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(EQUIPMENT_SLOTS, args[1]) : Collections.emptyList();
    }

    // setItem(EquipmentSlot) and setDropChance(EquipmentSlot) are newer than most versions this runs on,
    // the per-slot setters go back to 1.8 (with a single hand there)
    @SuppressWarnings("deprecation")
    private void setSlot(EntityEquipment equipment, EquipmentSlot slot, ItemStack item, boolean noDrop) {
        try {
            equipment.setItem(slot, item);
            if (noDrop)
                equipment.setDropChance(slot, 0);
            return;
        } catch (LinkageError ignored) {
        }
        switch (slot.name()) {
            case "HAND":
                try {
                    equipment.setItemInMainHand(item);
                    if (noDrop) equipment.setItemInMainHandDropChance(0);
                } catch (LinkageError ex) {
                    equipment.setItemInHand(item);
                    if (noDrop) equipment.setItemInHandDropChance(0);
                }
                break;
            case "OFF_HAND":
                equipment.setItemInOffHand(item);
                if (noDrop) equipment.setItemInOffHandDropChance(0);
                break;
            case "HEAD":
                equipment.setHelmet(item);
                if (noDrop) equipment.setHelmetDropChance(0);
                break;
            case "CHEST":
                equipment.setChestplate(item);
                if (noDrop) equipment.setChestplateDropChance(0);
                break;
            case "LEGS":
                equipment.setLeggings(item);
                if (noDrop) equipment.setLeggingsDropChance(0);
                break;
            case "FEET":
                equipment.setBoots(item);
                if (noDrop) equipment.setBootsDropChance(0);
                break;
            default:
                throw new IllegalArgumentException("Unsupported slot " + slot);
        }
    }

    // getItemInMainHand is 1.9+
    @SuppressWarnings("deprecation")
    private ItemStack itemInHand(Player player) {
        try {
            return player.getInventory().getItemInMainHand();
        } catch (LinkageError ex) {
            return player.getItemInHand();
        }
    }

    private EquipmentSlot parseSlot(String arg) {
        final String name;
        switch (arg.toLowerCase(Locale.ROOT)) {
            case "hand":
            case "mainhand":
                name = "HAND";
                break;
            case "offhand":
                name = "OFF_HAND";
                break;
            case "head":
            case "helmet":
                name = "HEAD";
                break;
            case "chest":
            case "chestplate":
                name = "CHEST";
                break;
            case "legs":
            case "leggings":
                name = "LEGS";
                break;
            case "feet":
            case "boots":
                name = "FEET";
                break;
            default:
                name = arg.toUpperCase(Locale.ROOT);
        }
        try {
            return EquipmentSlot.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private EquipmentSlot defaultSlot(ItemStack item) {
        if (item.getType() == Material.AIR) return EquipmentSlot.HAND;
        try {
            return item.getType().getEquipmentSlot();
        } catch (Throwable ex) {
            return EquipmentSlot.HAND;
        }
    }

}
