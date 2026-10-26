package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.commands.modules.entity.*;
import me.pafias.putils.CC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class EntityCommand extends ICommand {

    // Order here is the order shown in help and tab completion
    private final List<EntitySubcommand> subcommands = List.of(
            new SpawnSubcommand(),
            new DeleteSubcommand(),
            new MoveSubcommand(),
            new GravitySubcommand(),
            new AgeSubcommand(),
            new TeleportSubcommand(),
            new GodSubcommand(),
            new GlowSubcommand(),
            new NameSubcommand(),
            new RideSubcommand(),
            new InvisibilitySubcommand(),
            new AiSubcommand(),
            new OwnerSubcommand(),
            new TargetSubcommand(),
            new PoseSubcommand(),
            new AttributeSubcommand("scale", "scale", "scale", "size"),
            new AttributeSubcommand("movement_speed", "speed", "speed"),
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

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        final EntitySubcommand subcommand = args.length == 0 ? null : getSubcommand(args[0]);
        if (subcommand == null) {
            help(player, label);
            return;
        }
        subcommand.execute(player, label, args);
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            final String arg = args[0].toLowerCase();
            return subcommands.stream()
                    .map(EntitySubcommand::getName)
                    .filter(s -> s.startsWith(arg))
                    .toList();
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
            player.sendMessage(CC.t("&2/" + label + " " + subcommand.getName() + usage + " &7- " + subcommand.getDescription()));
        }
    }

}
