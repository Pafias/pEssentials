package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.Reflection;
import org.bukkit.DyeColor;
import org.bukkit.entity.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class VariantSubcommand extends EntitySubcommand {

    public VariantSubcommand() {
        super("[variant]", "Change the variant/color of an entity", "variant", "type");
    }

    @Override
    public void execute(Player player, String label, String[] args) {
        final Entity entity = requireEntity(player, true);
        if (entity == null) return;
        final Map<String, Runnable> variants = getVariants(entity);
        if (variants.isEmpty()) {
            player.sendMessage(CC.t("&cThis (type of) entity has no variants."));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(CC.t("&6Variants: &7" + join(variants.keySet())));
            return;
        }
        String variant = args[1].toLowerCase(Locale.ROOT);
        if (variant.equals("random")) {
            final List<String> keys = new ArrayList<>(variants.keySet());
            variant = keys.get(ThreadLocalRandom.current().nextInt(keys.size()));
        }
        final Runnable setter = variants.get(variant);
        if (setter == null) {
            player.sendMessage(CC.t("&cInvalid variant! &7(" + join(variants.keySet()) + ")"));
            return;
        }
        setter.run();
        Reflection.sendActionbar(player, CC.t("&6Entity variant set to &b" + variant));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        if (args.length != 2) return Collections.emptyList();
        final Entity entity = resolveEntity(player, true);
        if (entity == null) return Collections.emptyList();
        final List<String> options = new ArrayList<>(getVariants(entity).keySet());
        if (!options.isEmpty()) options.add("random");
        return filter(options, args[1]);
    }

    private Map<String, Runnable> getVariants(final Entity entity) {
        final Map<String, Runnable> variants = new LinkedHashMap<>();
        if (entity instanceof Sheep) {
            for (final DyeColor color : DyeColor.values())
                put(variants, color.name(), new Runnable() {
                    @Override
                    public void run() {
                        ((Sheep) entity).setColor(color);
                    }
                });
        } else if (entity instanceof Creeper) {
            put(variants, "charged", new Runnable() {
                @Override
                public void run() {
                    ((Creeper) entity).setPowered(true);
                }
            });
            put(variants, "normal", new Runnable() {
                @Override
                public void run() {
                    ((Creeper) entity).setPowered(false);
                }
            });
        } else if (entity instanceof Horse) {
            for (final Horse.Color color : Horse.Color.values())
                put(variants, color.name(), new Runnable() {
                    @Override
                    public void run() {
                        ((Horse) entity).setColor(color);
                    }
                });
            for (final Horse.Style style : Horse.Style.values())
                put(variants, "style_" + style.name(), new Runnable() {
                    @Override
                    public void run() {
                        ((Horse) entity).setStyle(style);
                    }
                });
        } else if (entity instanceof Villager) {
            for (final Villager.Profession profession : Villager.Profession.values())
                put(variants, profession.name(), new Runnable() {
                    @Override
                    public void run() {
                        ((Villager) entity).setProfession(profession);
                    }
                });
        } else if (entity instanceof Ocelot) {
            for (final Ocelot.Type type : Ocelot.Type.values())
                put(variants, type.name(), new Runnable() {
                    @Override
                    public void run() {
                        ((Ocelot) entity).setCatType(type);
                    }
                });
        } else if (entity instanceof Skeleton) {
            for (final Skeleton.SkeletonType type : Skeleton.SkeletonType.values())
                put(variants, type.name(), new Runnable() {
                    @Override
                    public void run() {
                        ((Skeleton) entity).setSkeletonType(type);
                    }
                });
        }
        return variants;
    }

    private static void put(Map<String, Runnable> variants, String name, Runnable setter) {
        variants.put(name.toLowerCase(Locale.ROOT), setter);
    }

    private static String join(Collection<String> names) {
        final StringBuilder sb = new StringBuilder();
        for (String name : names)
            sb.append(sb.length() > 0 ? ", " : "").append(name);
        return sb.toString();
    }

}
