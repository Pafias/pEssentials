package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class EquipSubcommand extends EntitySubcommand {

    private static final List<String> EQUIPMENT_SLOTS = List.of("hand", "offhand", "head", "chest", "legs", "feet", "body", "saddle");

    public EquipSubcommand() {
        super("[slot]", "Put the item in your hand on an entity", "equip");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        final EntityEquipment equipment = entity instanceof LivingEntity livingEntity ? livingEntity.getEquipment() : null;
        if (equipment == null) {
            player.sendMessage(CC.t("&cThis (type of) entity cannot hold equipment."));
            return;
        }
        final ItemStack item = player.getInventory().getItemInMainHand().clone();
        final EquipmentSlot slot;
        if (args.length >= 2) {
            slot = parseSlot(args[1]);
            if (slot == null) {
                player.sendMessage(CC.t("&cInvalid slot! &7(" + String.join(", ", EQUIPMENT_SLOTS) + ")"));
                return;
            }
        } else {
            slot = defaultSlot(item);
        }
        try {
            equipment.setItem(slot, item);
            if (entity instanceof Mob) {
                equipment.setDropChance(slot, 0);
            }
        } catch (IllegalArgumentException ex) {
            player.sendMessage(CC.t("&cThis (type of) entity can't use that slot."));
            return;
        }
        player.sendActionBar(CC.t(item.getType().isAir()
                ? "&6Cleared entity slot &b" + slot.name().toLowerCase()
                : "&6Equipped &b" + item.getType().name().toLowerCase() + " &6in slot &b" + slot.name().toLowerCase()));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? filter(EQUIPMENT_SLOTS, args[1]) : Collections.emptyList();
    }

    private EquipmentSlot parseSlot(String arg) {
        final String name = switch (arg.toLowerCase(Locale.ROOT)) {
            case "hand", "mainhand" -> "HAND";
            case "offhand" -> "OFF_HAND";
            case "head", "helmet" -> "HEAD";
            case "chest", "chestplate" -> "CHEST";
            case "legs", "leggings" -> "LEGS";
            case "feet", "boots" -> "FEET";
            default -> arg.toUpperCase(Locale.ROOT);
        };
        try {
            return EquipmentSlot.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private EquipmentSlot defaultSlot(ItemStack item) {
        if (item.getType().isAir()) return EquipmentSlot.HAND;
        try {
            return item.getType().getEquipmentSlot();
        } catch (Throwable ex) {
            return EquipmentSlot.HAND;
        }
    }

}
