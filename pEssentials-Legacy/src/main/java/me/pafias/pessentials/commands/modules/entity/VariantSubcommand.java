package me.pafias.pessentials.commands.modules.entity;

import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import org.bukkit.DyeColor;
import org.bukkit.entity.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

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
            player.sendMessage(LCC.t("&cThis (type of) entity has no variants."));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(LCC.t("&6Variants: &7" + String.join(", ", variants.keySet())));
            return;
        }
        String variant = args[1].toLowerCase(Locale.ROOT);
        if (variant.equals("random")) {
            final List<String> keys = new ArrayList<>(variants.keySet());
            variant = keys.get(ThreadLocalRandom.current().nextInt(keys.size()));
        }
        final Runnable setter = variants.get(variant);
        if (setter == null) {
            player.sendMessage(LCC.t("&cInvalid variant! &7(" + String.join(", ", variants.keySet()) + ")"));
            return;
        }
        setter.run();
        Reflection.sendActionbar(player, LCC.t("&6Entity variant set to &b" + variant));
    }

    @Override
    public List<String> tabComplete(Player player, String[] args) {
        if (args.length != 2) return Collections.emptyList();
        final Entity entity = EntityResolver.resolveEntity(player, true);
        if (entity == null) return Collections.emptyList();
        final List<String> options = new ArrayList<>(getVariants(entity).keySet());
        if (!options.isEmpty()) options.add("random");
        return filter(options, args[1]);
    }

    private Map<String, Runnable> getVariants(Entity entity) {
        final Map<String, Runnable> variants = new LinkedHashMap<>();
        // Many of these types don't exist on older servers, and touching a missing class throws,
        // so every type gets its own try
        attempt(() -> {
            if (entity instanceof Sheep)
                addEnum(variants, DyeColor.values(), ((Sheep) entity)::setColor);
        });
        attempt(() -> {
            if (entity instanceof Creeper) {
                final Creeper creeper = (Creeper) entity;
                variants.put("charged", () -> creeper.setPowered(true));
                variants.put("normal", () -> creeper.setPowered(false));
            }
        });
        attempt(() -> {
            if (entity instanceof Horse) {
                final Horse horse = (Horse) entity;
                addEnum(variants, Horse.Color.values(), horse::setColor);
                for (Horse.Style style : Horse.Style.values()) {
                    variants.put("style_" + style.name().toLowerCase(Locale.ROOT), () -> horse.setStyle(style));
                }
            }
        });
        attempt(() -> {
            if (entity instanceof Rabbit)
                addEnum(variants, Rabbit.Type.values(), ((Rabbit) entity)::setRabbitType);
        });
        attempt(() -> {
            if (entity instanceof Villager)
                addEnum(variants, Villager.Profession.values(), ((Villager) entity)::setProfession);
        });
        attempt(() -> {
            if (entity instanceof Shulker)
                addEnum(variants, DyeColor.values(), ((Shulker) entity)::setColor);
        });
        attempt(() -> {
            if (entity instanceof Llama)
                addEnum(variants, Llama.Color.values(), ((Llama) entity)::setColor);
        });
        attempt(() -> {
            if (entity instanceof Parrot)
                addEnum(variants, Parrot.Variant.values(), ((Parrot) entity)::setVariant);
        });
        attempt(() -> {
            if (entity instanceof Cat)
                addEnum(variants, Cat.Type.values(), ((Cat) entity)::setCatType);
        });
        attempt(() -> {
            if (entity instanceof Fox)
                addEnum(variants, Fox.Type.values(), ((Fox) entity)::setFoxType);
        });
        attempt(() -> {
            if (entity instanceof MushroomCow)
                addEnum(variants, MushroomCow.Variant.values(), ((MushroomCow) entity)::setVariant);
        });
        attempt(() -> {
            if (entity instanceof Panda) {
                final Panda panda = (Panda) entity;
                addEnum(variants, Panda.Gene.values(), (Panda.Gene gene) -> {
                    panda.setMainGene(gene);
                    panda.setHiddenGene(gene);
                });
            }
        });
        attempt(() -> {
            if (entity instanceof Axolotl)
                addEnum(variants, Axolotl.Variant.values(), ((Axolotl) entity)::setVariant);
        });
        attempt(() -> {
            if (entity instanceof Frog)
                addEnum(variants, Frog.Variant.values(), ((Frog) entity)::setVariant);
        });
        attempt(() -> {
            if (entity instanceof ZombieVillager)
                addEnum(variants, Villager.Profession.values(), ((ZombieVillager) entity)::setVillagerProfession);
        });
        return variants;
    }

    private void attempt(Runnable runnable) {
        try {
            runnable.run();
        } catch (Throwable ignored) {
        }
    }

    // Takes Object[] and not T[]: checking that a Panda.Gene[] is an Enum[] makes the verifier load Panda.Gene,
    // which fails the whole class on servers that don't have it
    @SuppressWarnings("unchecked")
    private <T> void addEnum(Map<String, Runnable> variants, Object[] values, Consumer<T> setter) {
        for (Object value : values) {
            variants.put(((Enum<?>) value).name().toLowerCase(Locale.ROOT), () -> setter.accept((T) value));
        }
    }


}
