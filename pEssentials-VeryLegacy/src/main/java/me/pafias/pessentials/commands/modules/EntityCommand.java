package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.commands.modules.entity.*;
import me.pafias.pessentials.util.CC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class EntityCommand extends ICommand {

    // Order here is the order shown in help and tab completion
    private final List<EntitySubcommand> subcommands = Arrays.asList(
            new SpawnSubcommand(),
            new DeleteSubcommand(),
            new MoveSubcommand(true),
            new MoveSubcommand(false),
            new AgeSubcommand(),
            new TeleportSubcommand(),
            new NameSubcommand(),
            new RideSubcommand(),
            new InvisibilitySubcommand(),
            new OwnerSubcommand(),
            new TargetSubcommand(),
            new HealthSubcommand(),
            new InfoSubcommand(),
            new EquipSubcommand(),
            new LeashSubcommand(),
            new LaunchSubcommand(),
            new StackSubcommand(),
            new CloneSubcommand(),
            new VariantSubcommand(),
            new SelectSubcommand(),
            new KillallSubcommand()
    );

    public EntityCommand() {
        super("entity", "essentials.entity", "Entity utils", "/e", "e");
    }

    // Every subcommand has its own permission, like essentials.entity.spawn
    private boolean canUse(CommandSender sender, EntitySubcommand subcommand) {
        return sender.hasPermission("essentials.entity." + subcommand.getName());
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        final EntitySubcommand subcommand = args.length == 0 ? null : getSubcommand(args[0]);
        if (subcommand == null || !canUse(player, subcommand)) {
            help(player, label);
            return;
        }
        subcommand.execute(player, label, args);
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player))
            return Collections.emptyList();
        final Player player = (Player) sender;
        if (args.length == 1) {
            final String arg = args[0].toLowerCase();
            final List<String> list = new ArrayList<>();
            for (EntitySubcommand subcommand : subcommands) {
                if (canUse(player, subcommand) && subcommand.getName().startsWith(arg))
                    list.add(subcommand.getName());
            }
            return list;
        }
        final EntitySubcommand subcommand = getSubcommand(args[0]);
        return subcommand == null || !canUse(player, subcommand) ? Collections.<String>emptyList() : subcommand.tabComplete(player, args);
    }

    private EntitySubcommand getSubcommand(String name) {
        for (EntitySubcommand subcommand : subcommands) {
            for (String alias : subcommand.getNames()) {
                if (alias.equalsIgnoreCase(name))
                    return subcommand;
            }
        }
        return null;
    }

    private void help(Player player, String label) {
        for (EntitySubcommand subcommand : subcommands) {
            if (!canUse(player, subcommand)) continue;
            final String usage = subcommand.getUsage().isEmpty() ? "" : " " + subcommand.getUsage();
            player.sendMessage(CC.t("&2/" + label + " " + subcommand.getName() + usage + " &7- " + subcommand.getDescription()));
        }
    }

}
