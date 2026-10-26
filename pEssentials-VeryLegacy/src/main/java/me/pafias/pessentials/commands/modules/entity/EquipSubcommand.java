package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class EquipSubcommand extends EntitySubcommand {

    // There's a single hand, and no off hand, on these versions
    private static final List<String> EQUIPMENT_SLOTS = Arrays.asList("hand", "head", "chest", "legs", "feet");

    public EquipSubcommand() {
        super("[slot]", "Put the item in your hand on an entity (empty hand clears the slot)", "equip");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        final EntityEquipment equipment = entity instanceof LivingEntity ? ((LivingEntity) entity).getEquipment() : null;
        if (equipment == null) {
            player.sendMessage(CC.t("&cThis (type of) entity has no equipment."));
            return;
        }
        final ItemStack hand = player.getItemInHand();
        final ItemStack item = hand == null ? new ItemStack(Material.AIR) : hand.clone();
        final String slot = args.length >= 2 ? parseSlot(args[1]) : defaultSlot(item);
        if (slot == null) {
            player.sendMessage(CC.t("&cInvalid slot! &7(" + join(EQUIPMENT_SLOTS) + ")"));
            return;
        }
        // Mobs would drop what they're given, players never had it to begin with
        final boolean noDrop = !(entity instanceof Player);
        switch (slot) {
            case "hand":
                equipment.setItemInHand(item);
                if (noDrop) equipment.setItemInHandDropChance(0);
                break;
            case "head":
                equipment.setHelmet(item);
                if (noDrop) equipment.setHelmetDropChance(0);
                break;
            case "chest":
                equipment.setChestplate(item);
                if (noDrop) equipment.setChestplateDropChance(0);
                break;
            case "legs":
                equipment.setLeggings(item);
                if (noDrop) equipment.setLeggingsDropChance(0);
                break;
            default:
                equipment.setBoots(item);
                if (noDrop) equipment.setBootsDropChance(0);
        }
        Reflection.sendActionbar(player, CC.t(item.getType() == Material.AIR
                ? "&6Cleared entity slot &b" + slot
                : "&6Equipped &b" + item.getType().name().toLowerCase(Locale.ROOT) + " &6in slot &b" + slot));
    }

    private static String parseSlot(String arg) {
        switch (arg.toLowerCase(Locale.ROOT)) {
            case "hand":
            case "mainhand":
                return "hand";
            case "head":
            case "helmet":
                return "head";
            case "chest":
            case "chestplate":
                return "chest";
            case "legs":
            case "leggings":
                return "legs";
            case "feet":
            case "boots":
                return "feet";
            default:
                return null;
        }
    }

    // Armor goes where it's worn, anything else in the hand
    private static String defaultSlot(ItemStack item) {
        final String name = item.getType().name();
        if (name.endsWith("_HELMET") || name.equals("PUMPKIN") || name.equals("SKULL_ITEM")) return "head";
        if (name.endsWith("_CHESTPLATE")) return "chest";
        if (name.endsWith("_LEGGINGS")) return "legs";
        if (name.endsWith("_BOOTS")) return "feet";
        return "hand";
    }

    private static String join(List<String> list) {
        final StringBuilder sb = new StringBuilder();
        for (String s : list)
            sb.append(sb.length() > 0 ? ", " : "").append(s);
        return sb.toString();
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(EQUIPMENT_SLOTS, args[1]) : Collections.<String>emptyList();
    }

}
