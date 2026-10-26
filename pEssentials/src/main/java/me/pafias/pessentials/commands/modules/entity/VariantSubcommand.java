package me.pafias.pessentials.commands.modules.entity;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import me.pafias.putils.CC;
import org.bukkit.DyeColor;
import org.bukkit.Keyed;
import org.bukkit.Registry;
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
            player.sendMessage(CC.t("&cThis (type of) entity has no variants."));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(CC.t("&6Variants: &7" + String.join(", ", variants.keySet())));
            return;
        }
        String variant = args[1].toLowerCase(Locale.ROOT);
        if (variant.equals("random")) {
            final List<String> keys = new ArrayList<>(variants.keySet());
            variant = keys.get(ThreadLocalRandom.current().nextInt(keys.size()));
        }
        final Runnable setter = variants.get(variant);
        if (setter == null) {
            player.sendMessage(CC.t("&cInvalid variant! &7(" + String.join(", ", variants.keySet()) + ")"));
            return;
        }
        setter.run();
        player.sendActionBar(CC.t("&6Entity variant set to &b" + variant));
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
        // Some of these types/registries don't exist on older servers
        try {
            if (entity instanceof Sheep sheep) {
                addEnum(variants, DyeColor.values(), sheep::setColor);
            } else if (entity instanceof Shulker shulker) {
                addEnum(variants, DyeColor.values(), shulker::setColor);
            } else if (entity instanceof Horse horse) {
                addEnum(variants, Horse.Color.values(), horse::setColor);
                for (Horse.Style style : Horse.Style.values()) {
                    variants.put("style_" + style.name().toLowerCase(Locale.ROOT), () -> horse.setStyle(style));
                }
            } else if (entity instanceof Llama llama) {
                addEnum(variants, Llama.Color.values(), llama::setColor);
            } else if (entity instanceof Parrot parrot) {
                addEnum(variants, Parrot.Variant.values(), parrot::setVariant);
            } else if (entity instanceof Rabbit rabbit) {
                addEnum(variants, Rabbit.Type.values(), rabbit::setRabbitType);
            } else if (entity instanceof Axolotl axolotl) {
                addEnum(variants, Axolotl.Variant.values(), axolotl::setVariant);
            } else if (entity instanceof Fox fox) {
                addEnum(variants, Fox.Type.values(), fox::setFoxType);
            } else if (entity instanceof MushroomCow mooshroom) {
                addEnum(variants, MushroomCow.Variant.values(), mooshroom::setVariant);
            } else if (entity instanceof Panda panda) {
                addEnum(variants, Panda.Gene.values(), gene -> {
                    panda.setMainGene(gene);
                    panda.setHiddenGene(gene);
                });
            } else if (entity instanceof Creeper creeper) {
                variants.put("charged", () -> creeper.setPowered(true));
                variants.put("normal", () -> creeper.setPowered(false));
            } else if (entity instanceof Cat cat) {
                addKeyed(variants, Registry.CAT_VARIANT, cat::setCatType);
            } else if (entity instanceof Wolf wolf) {
                addKeyed(variants, Registry.WOLF_VARIANT, wolf::setVariant);
            } else if (entity instanceof Frog frog) {
                addKeyed(variants, Registry.FROG_VARIANT, frog::setVariant);
            } else if (entity instanceof Villager villager) {
                addKeyed(variants, Registry.VILLAGER_PROFESSION, villager::setProfession);
            } else if (entity instanceof ZombieVillager zombieVillager) {
                addKeyed(variants, Registry.VILLAGER_PROFESSION, zombieVillager::setVillagerProfession);
            } else if (entity instanceof Pig pig) {
                addKeyed(variants, RegistryAccess.registryAccess().getRegistry(RegistryKey.PIG_VARIANT), pig::setVariant);
            } else if (entity instanceof Cow cow) {
                addKeyed(variants, RegistryAccess.registryAccess().getRegistry(RegistryKey.COW_VARIANT), cow::setVariant);
            } else if (entity instanceof Chicken chicken) {
                addKeyed(variants, RegistryAccess.registryAccess().getRegistry(RegistryKey.CHICKEN_VARIANT), chicken::setVariant);
            }
        } catch (Throwable ignored) {
        }
        return variants;
    }

    private <T extends Enum<T>> void addEnum(Map<String, Runnable> variants, T[] values, Consumer<T> setter) {
        for (T value : values) {
            variants.put(value.name().toLowerCase(Locale.ROOT), () -> setter.accept(value));
        }
    }

    private <T extends Keyed> void addKeyed(Map<String, Runnable> variants, Iterable<T> registry, Consumer<T> setter) {
        for (T value : registry) {
            variants.put(value.getKey().getKey(), () -> setter.accept(value));
        }
    }

}
