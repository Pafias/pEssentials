package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class GravitySubcommand extends EntitySubcommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public GravitySubcommand() {
        super(PARSER.usage(), "Toggle gravity mode for an entity", "gravity");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        entity.setGravity(CommonOptions.toggle(parsed, entity.hasGravity()));
        Reflection.sendActionbar(player, LCC.t("&6Entity gravity: &r" + (entity.hasGravity() ? "&aON" : "&cOFF")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

}
