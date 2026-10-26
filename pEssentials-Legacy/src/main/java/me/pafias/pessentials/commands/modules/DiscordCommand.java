package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.CC;
import me.pafias.putils.LCC;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class DiscordCommand extends ICommand {

    public DiscordCommand() {
        super("discord", "essentials.discord", "Show the discord invite link", "/discord", "dc");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        final String link = plugin.getConfig().getString("discord_link");
        if (link == null || link.isEmpty()) {
            sender.sendMessage(LCC.t("&cThere is no discord link available :("));
            return;
        }
        CommandSender target;
        if (args.length >= 1 && sender.hasPermission(getPermission() + ".others"))
            target = plugin.getServer().getPlayer(args[0]);
        else target = sender;
        if (target == null) {
            sender.sendMessage(LCC.t("&cPlayer not found!"));
            return;
        }
        try {
            target.sendMessage(CC.a(link)
                    .clickEvent(net.kyori.adventure.text.event.ClickEvent.openUrl(link))
                    .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(CC.a("&7&oClick to open"))));
        } catch (Throwable t) {
            if (target instanceof Player) {
                final ComponentBuilder builder = new ComponentBuilder(link);
                builder.event(new ClickEvent(ClickEvent.Action.OPEN_URL, link));
                builder.event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(LCC.t("&7&oClick to open")).create()));
                ((Player) target).spigot().sendMessage(builder.create());
            } else
                target.sendMessage(link);
        }
        if (target != sender)
            sender.sendMessage(LCC.t("&6Sent the discord link to &d" + target.getName()));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return Collections.emptyList();
    }

}
