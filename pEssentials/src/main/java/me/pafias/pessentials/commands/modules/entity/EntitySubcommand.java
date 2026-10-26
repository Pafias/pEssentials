package me.pafias.pessentials.commands.modules.entity;

import lombok.Getter;
import me.pafias.pessentials.pEssentials;
import me.pafias.putils.CC;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Getter
public abstract class EntitySubcommand {

    protected final pEssentials plugin = pEssentials.get();

    private final List<String> names;
    private final String usage;
    private final String description;

    protected EntitySubcommand(String usage, String description, String... names) {
        this.usage = usage;
        this.description = description;
        this.names = List.of(names);
    }

    public String getName() {
        return names.get(0);
    }

    public abstract void execute(Player player, String label, String[] args);

    public List<String> tabComplete(Player player, String[] args) {
        return Collections.emptyList();
    }

    // Resolves the entity to act on, telling the player if there is none
    protected Entity requireEntity(Player player, boolean ignorePlayers) {
        final Entity entity = EntityResolver.resolveEntity(player, ignorePlayers);
        if (entity == null) {
            player.sendMessage(CC.t("&cNo entity found."));
        }
        return entity;
    }

    protected static List<String> filter(Collection<String> options, String arg) {
        final String lower = arg.toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.startsWith(lower)).toList();
    }

    protected static List<String> entityTypes(String arg) {
        final String lower = arg.toLowerCase();
        final List<String> list = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.getName() == null) continue;
            final String name = type.getName().toLowerCase();
            if (name.startsWith(lower)) {
                list.add(name);
            }
        }
        return list;
    }

    protected static String format(double value) {
        return String.format("%.2f", value);
    }

    protected static String bool(boolean value) {
        return value ? "&aYES" : "&cNO";
    }

}
