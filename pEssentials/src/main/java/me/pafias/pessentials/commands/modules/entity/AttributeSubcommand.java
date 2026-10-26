package me.pafias.pessentials.commands.modules.entity;

import me.pafias.putils.CC;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

// View or set the base value of an attribute, e.g. scale or movement speed
public class AttributeSubcommand extends EntitySubcommand {

    private final String key;
    private final String display;

    public AttributeSubcommand(String key, String display, String... names) {
        super("[" + display + "|reset]", "View or set the " + display + " of an entity", names);
        this.key = key;
        this.display = display;
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        final AttributeInstance attribute = entity instanceof LivingEntity livingEntity ? EntityResolver.getAttribute(livingEntity, key) : null;
        if (attribute == null) {
            player.sendMessage(CC.t("&cThis (type of) entity has no " + display + " (or this server version doesn't support it)."));
            return;
        }
        if (args.length >= 2) {
            try {
                attribute.setBaseValue(args[1].equalsIgnoreCase("reset") ? attribute.getDefaultValue() : Double.parseDouble(args[1]));
            } catch (IllegalArgumentException ex) {
                player.sendMessage(CC.t("&cInvalid " + display + "."));
                return;
            }
        }
        player.sendActionBar(CC.t("&6Entity " + display + ": &b" + format(attribute.getValue())));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return args.length == 2 ? Collections.singletonList("reset") : Collections.emptyList();
    }

}
