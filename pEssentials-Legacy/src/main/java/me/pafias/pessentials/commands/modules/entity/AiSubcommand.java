package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.pessentials.commands.CommonOptions;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AiSubcommand extends EntitySubcommand {

    private static final ArgParser PARSER = new ArgParser(CommonOptions.on(), CommonOptions.off());

    public AiSubcommand() {
        super(PARSER.usage(), "Toggle AI on an entity", "ai", "aware", "awareness");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final ParsedArgs parsed = PARSER.parse(args);
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        final List<String> states = new ArrayList<>();
        if (isMob(entity) && isAwareSupported()) {
            final Mob mob = (Mob) entity;
            mob.setAware(CommonOptions.toggle(parsed, mob.isAware()));
            states.add(mob.isAware() ? "&aAWARE" : "&cUNAWARE");
        }
        if (entity instanceof LivingEntity) {
            final LivingEntity livingEntity = (LivingEntity) entity;
            livingEntity.setAI(CommonOptions.toggle(parsed, livingEntity.hasAI()));
            states.add(livingEntity.hasAI() ? "&aAI ON" : "&cAI OFF");
        }
        if (states.isEmpty()) {
            player.sendMessage(LCC.t("&cThis (type of) entity has no AI."));
            return;
        }
        Reflection.sendActionbar(player, LCC.t("&6Entity AI toggled: " + String.join("&6, ", states)));
    }

    // Mob#setAware is Paper 1.13+
    private boolean isAwareSupported() {
        try {
            Mob.class.getMethod("setAware", boolean.class);
            return true;
        } catch (NoSuchMethodException | NoClassDefFoundError ex) {
            return false;
        }
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        return PARSER.complete(player, args, (index, current) -> Collections.emptyList());
    }

}
