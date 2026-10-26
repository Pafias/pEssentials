package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class NameSubcommand extends EntitySubcommand {

    // Options only before the name, so names can contain dashes
    private static final ArgParser PARSER = new ArgParser(Option.flag('h', "hidden", "Don't show the name above the entity"))
            .stopAfter(2);

    public NameSubcommand() {
        super(PARSER.usage() + " [name]", "Change the name of an entity", "name", "customname");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final boolean hidden = parsed.has("hidden");
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        if (parsed.size() < 2) {
            entity.setCustomNameVisible(!hidden && !entity.isCustomNameVisible());
            Reflection.sendActionbar(player, LCC.t("&6Entity name visibility: " + (entity.isCustomNameVisible() ? "&aVISIBLE" : "&cINVISIBLE")));
            return;
        }
        final String name = parsed.joinFrom(1);
        entity.setCustomNameVisible(!hidden);
        final String suffix = hidden ? " &7(hidden)" : "";
        entity.setCustomName(LCC.t(name));
        Reflection.sendActionbar(player, LCC.t("&6Entity name: &r" + entity.getCustomName() + suffix));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

}
