package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.commands.modules.entity.*;
import me.pafias.putils.LCC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class EntityCommand extends ICommand {

    // Order here is the order shown in help and tab completion
    private final List<EntitySubcommand> subcommands = new ArrayList<>();

    {
        add(() -> new SpawnSubcommand());
        add(() -> new DeleteSubcommand());
        add(() -> new MoveSubcommand(true));
        add(() -> new MoveSubcommand(false));
        add(() -> new GravitySubcommand());
        add(() -> new AgeSubcommand());
        add(() -> new TeleportSubcommand());
        add(() -> new GodSubcommand());
        add(() -> new GlowSubcommand());
        add(() -> new NameSubcommand());
        add(() -> new RideSubcommand());
        add(() -> new InvisibilitySubcommand());
        add(() -> new AiSubcommand());
        add(() -> new OwnerSubcommand());
        add(() -> new TargetSubcommand());
        add(() -> new PoseSubcommand());
        add(() -> new AttributeSubcommand("movement_speed", "speed", "speed"));
        add(() -> new HealthSubcommand());
        add(() -> new InfoSubcommand());
        add(() -> new EquipSubcommand());
        add(() -> new LeashSubcommand());
        add(() -> new LaunchSubcommand());
        add(() -> new StackSubcommand());
        add(() -> new CloneSubcommand());
        add(() -> new VariantSubcommand());
        add(() -> new SelectSubcommand());
        add(() -> new KillallSubcommand());
    }

    // A subcommand that uses classes this server doesn't have can fail to load, so it's left out instead
    private void add(Supplier<EntitySubcommand> subcommand) {
        try {
            subcommands.add(subcommand.get());
        } catch (LinkageError ex) {
            plugin.getLogger().info("An entity subcommand isn't available on this server version: " + ex);
        }
    }

    public EntityCommand() {
        super("entity", "essentials.entity", "Entity utils", "/e", "e");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        final EntitySubcommand subcommand = args.length == 0 ? null : getSubcommand(args[0]);
        if (subcommand == null) {
            help(player, label);
            return;
        }
        try {
            subcommand.execute(player, label, args);
        } catch (LinkageError ex) {
            // Methods or classes this server version doesn't have
            player.sendMessage(LCC.t("&cThis server version doesn't support that."));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            return Collections.emptyList();
        }
        final Player player = (Player) sender;
        if (args.length == 1) {
            final String arg = args[0].toLowerCase();
            return subcommands.stream()
                    .map(EntitySubcommand::getName)
                    .filter(s -> s.startsWith(arg))
                    .collect(Collectors.toList());
        }
        final EntitySubcommand subcommand = getSubcommand(args[0]);
        return subcommand == null ? Collections.emptyList() : subcommand.tabComplete(player, args);
    }

    private EntitySubcommand getSubcommand(String name) {
        for (EntitySubcommand subcommand : subcommands) {
            for (String alias : subcommand.getNames()) {
                if (alias.equalsIgnoreCase(name)) {
                    return subcommand;
                }
            }
        }
        return null;
    }

    private void help(Player player, String label) {
        for (EntitySubcommand subcommand : subcommands) {
            final String usage = subcommand.getUsage().isEmpty() ? "" : " " + subcommand.getUsage();
            player.sendMessage(LCC.t("&2/" + label + " " + subcommand.getName() + usage + " &7- " + subcommand.getDescription()));
        }
    }

}
