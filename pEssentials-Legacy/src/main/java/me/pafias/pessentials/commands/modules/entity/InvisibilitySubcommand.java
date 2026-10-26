package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class InvisibilitySubcommand extends EntitySubcommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public InvisibilitySubcommand() {
        super(PARSER.usage(), "Toggle invisibility for an entity", "invis", "invisible", "invisibility");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final Entity entity = requireEntity(player, false);
        if (entity == null) return;
        if (!(entity instanceof LivingEntity)) {
            player.sendMessage(LCC.t("&cThis (type of) entity cannot become invisible."));
            return;
        }
        final LivingEntity livingEntity = (LivingEntity) entity;
        livingEntity.setInvisible(CommonOptions.toggle(parsed, livingEntity.isInvisible()));
        Reflection.sendActionbar(player, LCC.t("&6Entity invisibility: " + (livingEntity.isInvisible() ? "&7INVISIBLE" : "&bVISIBLE")));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

}
