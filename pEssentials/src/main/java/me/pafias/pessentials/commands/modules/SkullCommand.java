package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.util.RandomUtils;
import me.pafias.putils.CC;
import me.pafias.putils.builders.SkullBuilder;
import me.pafias.putils.builders.TexturedSkullBuilder;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Collections;
import java.util.List;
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
            sender.sendMessage(CC.t("&c/" + label + " <player|base64 texture|skin url>"));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        if (PLAYER_NAME.matcher(args[0]).matches())
            givePlayerSkull(player, args[0]);
        else
            giveTexturedSkull(player, args[0]);
    }

    private void givePlayerSkull(Player player, String name) {
        new SkullBuilder(name).buildAsync().thenAccept(skull -> {
            player.getInventory().addItem(skull);
            final OfflinePlayer owner = ((SkullMeta) skull.getItemMeta()).getOwningPlayer();
            final String ownerName = owner != null && owner.getName() != null ? owner.getName() : name;
            player.sendMessage(CC.tf("&6Received skull of &d%s", ownerName));
        });
    }

    private void giveTexturedSkull(Player player, String texture) {
        TexturedSkullBuilder builder;
        if (texture.toLowerCase().startsWith("http")) {
            try {
                builder = new TexturedSkullBuilder(new URL(texture));
            } catch (MalformedURLException e) {
                player.sendMessage(CC.t("&cInvalid URL."));
                return;
            }
        } else {
            builder = new TexturedSkullBuilder(texture);
        }
        builder.buildAsync().thenAccept(skull -> {
            if (skull != null) {
                player.getInventory().addItem(skull);
                player.sendMessage(CC.t("&6Received skull"));
            } else {
                player.sendMessage(CC.t("&cFailed to create skull."));
            }
        });
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        else return Collections.emptyList();
    }

}
