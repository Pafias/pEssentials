package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.commands.modules.entity.EntitySubcommand;
import me.pafias.pessentials.commands.modules.textdisplay.*;
import me.pafias.putils.CC;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class TextdisplayCommand extends ICommand {

    // Text displays came in 1.19.4, the subcommands are only loaded on servers that have them.
    // Order here is the order shown in help and tab completion
    private final List<EntitySubcommand> subcommands = displaysSupported() ? List.of(
            new SpawnSubcommand(),
            new SelectSubcommand(),
            new TextSubcommand(),
            new BackgroundSubcommand(),
            new OpacitySubcommand(),
            new AlignSubcommand(),
            new LineWidthSubcommand(),
            new TextShadowSubcommand(),
            new SeeThroughSubcommand(),
            new BillboardSubcommand(),
            new ScaleSubcommand(),
            new RotateSubcommand(),
            new TranslateSubcommand(),
            new ResetSubcommand(),
            new MoveSubcommand(),
            new FaceSubcommand(),
            new BrightnessSubcommand(),
            new ViewRangeSubcommand(),
            new ShadowSubcommand(),
            new CullingSubcommand(),
            new InterpolationSubcommand(),
            new TeleportDurationSubcommand(),
            new InfoSubcommand(),
            new CloneSubcommand(),
            new DeleteSubcommand()
    ) : List.of();

    public TextdisplayCommand() {
        super("textdisplay", "essentials.textdisplay", "Text display utils", "/textdisplay [subcommand]", "tdisplay");
    }

    private static boolean displaysSupported() {
        try {
            Class.forName("org.bukkit.entity.TextDisplay");
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(CC.t("&cOnly players!"));
            return;
        }
        if (subcommands.isEmpty()) {
            player.sendMessage(CC.t("&cText displays need Minecraft 1.19.4 or newer."));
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
