package me.pafias.pessentials.commands.modules;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import me.pafias.putils.builders.LegacySkullBuilder;
import me.pafias.putils.builders.SkullBuilder;
import me.pafias.putils.builders.TexturedSkullBuilder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Field;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.regex.Pattern;

public class SkullCommand extends ICommand {

    // Anything that can't be a Minecraft name is treated as a texture
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public SkullCommand() {
        super("skull", "essentials.skull", "Get someone's skull, or a skull with a texture (base64 string or skin url)",
                "/skull <player|base64 texture|skin url>", "playerhead");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(LCC.t("&c/" + label + " <player|base64 texture|skin url>"));
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        if (PLAYER_NAME.matcher(args[0]).matches())
            givePlayerSkull(player, args[0]);
        else
            giveTexturedSkull(player, args[0]);
    }

    private void givePlayerSkull(Player player, String name) {
        // The legacy builder makes SKULL_ITEMs, which stopped existing in 1.13
        final CompletableFuture<ItemStack> skull = plugin.parseVersion() >= 13
                ? new SkullBuilder(name).buildAsync()
                : new LegacySkullBuilder(name).buildAsync();
        skull.whenComplete((item, ex) -> Tasks.runSync(() -> {
            // The skull is built off the main thread, the inventory is only touched back on it
            if (ex != null) {
                player.sendMessage(LCC.t("&cFailed to get that skull."));
                plugin.getLogger().log(Level.WARNING, "Failed to build the skull of " + name, ex);
                return;
            }
            player.getInventory().addItem(item);
            // No owner when the name doesn't belong to anyone, then it's just the name that was asked for
            final String owner = ((SkullMeta) item.getItemMeta()).getOwner();
            player.sendMessage(LCC.t("&6Received skull of &d" + (owner != null ? owner : name)));
        }));
    }

    private void giveTexturedSkull(Player player, String texture) {
        final boolean url = texture.toLowerCase().startsWith("http");
        if (url) {
            try {
                new URL(texture);
            } catch (MalformedURLException e) {
                player.sendMessage(LCC.t("&cInvalid URL."));
                return;
            }
        }
        if (plugin.parseVersion() < 13) {
            ItemStack skull;
            try {
                skull = legacyTexturedSkull(url ? base64FromUrl(texture) : texture);
            } catch (LinkageError ex) {
                // e.g. authlib lives in a different package on 1.7
                skull = null;
            }
            if (skull != null) {
                player.getInventory().addItem(skull);
                player.sendMessage(LCC.t("&6Received skull"));
            } else {
                player.sendMessage(LCC.t("&cFailed to create skull."));
            }
            return;
        }
        final TexturedSkullBuilder builder;
        try {
            builder = url ? new TexturedSkullBuilder(new URL(texture)) : new TexturedSkullBuilder(texture);
        } catch (MalformedURLException e) {
            player.sendMessage(LCC.t("&cInvalid URL."));
            return;
        }
        builder.buildAsync().thenAccept(skull -> {
            if (skull != null) {
                player.getInventory().addItem(skull);
                player.sendMessage(LCC.t("&6Received skull"));
            } else {
                player.sendMessage(LCC.t("&cFailed to create skull."));
            }
        });
    }

    private String base64FromUrl(String url) {
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    // Before 1.13 there's no profile API, so the texture goes straight into the meta's GameProfile
    private ItemStack legacyTexturedSkull(String base64) {
        final ItemStack skull = Reflection.getSkull();
        if (skull == null) return null;
        final ItemMeta meta = skull.getItemMeta();
        final GameProfile profile = new GameProfile(UUID.randomUUID(), null);
        profile.getProperties().put("textures", new Property("textures", base64));
        try {
            final Field field = meta.getClass().getDeclaredField("profile");
            field.setAccessible(true);
            field.set(meta, profile);
        } catch (ReflectiveOperationException ex) {
            return null;
        }
        skull.setItemMeta(meta);
        return skull;
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        else return Collections.emptyList();
    }

}
