package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.SkullType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import javax.xml.bind.DatatypeConverter;
import java.lang.reflect.Field;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public class SkullCommand extends ICommand {

    // Anything that can't be a Minecraft name is treated as a texture
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public SkullCommand() {
        super("skull", "essentials.skull", "Get someone's skull, or a skull with a texture (base64 string or skin url)",
                "/skull <player|base64 texture|skin url>", "playerhead");
    }

    @Override
    public void commandHandler(final CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(CC.t("&c/" + label + " <player|base64 texture|skin url>"));
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        if (PLAYER_NAME.matcher(args[0]).matches())
            givePlayerSkull(player, args[0]);
        else
            giveTexturedSkull(player, args[0]);
    }

    @SuppressWarnings("deprecation")
    private void givePlayerSkull(Player player, String name) {
        final ItemStack skull = new ItemStack(Material.SKULL_ITEM, 1, (short) SkullType.PLAYER.ordinal());
        final SkullMeta meta = (SkullMeta) skull.getItemMeta();
        final OfflinePlayer owner = plugin.getServer().getOfflinePlayer(name);
        meta.setOwner(owner.getName());
        skull.setItemMeta(meta);
        player.getInventory().addItem(skull);
        player.sendMessage(CC.t("&6Received skull of &d" + owner.getName()));
    }

    private void giveTexturedSkull(Player player, String texture) {
        final boolean url = texture.toLowerCase().startsWith("http");
        if (url) {
            try {
                new URL(texture);
            } catch (MalformedURLException e) {
                player.sendMessage(CC.t("&cInvalid URL."));
                return;
            }
        }
        final ItemStack skull;
        try {
            skull = texturedSkull(url ? base64FromUrl(texture) : texture);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            // 1.6 has no game profiles at all, so no textures either
            player.sendMessage(CC.t("&cThis server version doesn't support textured skulls."));
            return;
        }
        player.getInventory().addItem(skull);
        player.sendMessage(CC.t("&6Received skull"));
    }

    private static String base64FromUrl(String url) {
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        return DatatypeConverter.printBase64Binary(json.getBytes(StandardCharsets.UTF_8));
    }

    // There's no profile API on these versions, so the texture goes straight into the meta's GameProfile, all through reflection
    @SuppressWarnings("deprecation")
    private static ItemStack texturedSkull(String base64) throws ReflectiveOperationException {
        final Class<?> gameProfileClass = authlibClass("GameProfile");
        final Class<?> propertyClass = authlibClass("properties.Property");
        final Object profile = gameProfileClass.getConstructor(UUID.class, String.class).newInstance(UUID.randomUUID(), null);
        final Object properties = gameProfileClass.getMethod("getProperties").invoke(profile);
        final Object property = propertyClass.getConstructor(String.class, String.class).newInstance("textures", base64);
        properties.getClass().getMethod("put", Object.class, Object.class).invoke(properties, "textures", property);

        final ItemStack skull = new ItemStack(Material.SKULL_ITEM, 1, (short) SkullType.PLAYER.ordinal());
        final ItemMeta meta = skull.getItemMeta();
        final Field field = meta.getClass().getDeclaredField("profile");
        field.setAccessible(true);
        field.set(meta, profile);
        skull.setItemMeta(meta);
        return skull;
    }

    // Mojang's auth library is shaded into its own package on 1.7
    private static Class<?> authlibClass(String name) throws ClassNotFoundException {
        try {
            return Class.forName("com.mojang.authlib." + name);
        } catch (ClassNotFoundException ex) {
            return Class.forName("net.minecraft.util.com.mojang.authlib." + name);
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        return Collections.emptyList();
    }

}
