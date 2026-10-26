package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgParser;
import me.pafias.putils.args.Option;
import me.pafias.putils.args.ParsedArgs;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class SoundCommand extends ICommand {

    private static final ArgParser PARSER = new ArgParser(
            Option.value('v', "volume", "volume", "Volume, 1 is normal"),
            Option.value('p', "pitch", "pitch", "Pitch, 1 is normal")
    );

    public SoundCommand() {
        super("sound", "essentials.sound", "Sound utils", "/sound play/stop <player>/all [sound] [-v <volume>] [-p <pitch>]", "snd");
    }

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] rawArgs) {
        final ParsedArgs parsed = PARSER.parse(rawArgs);
        final String[] args = parsed.toArray();
        if (args.length == 0) {
            sender.sendMessage(LCC.t("&2/" + label + " play <player/all> <sound> [-v <volume>] [-p <pitch>] &f- Plays a sound"));
            sender.sendMessage(LCC.t("&2/" + label + " stop <player/all> &f- Stops a sound"));
            return;
        }
        if (args[0].equalsIgnoreCase("play") && sender.hasPermission("essentials.sound.play")) {
            Set<Player> target;
            Sound sound;
            if (args.length < 3) {
                sender.sendMessage(LCC.t("&c/" + label + " " + args[0] + " play <player/all> <sound> [-v <volume>] [-p <pitch>]"));
                return;
            }
            if (args[1].equalsIgnoreCase("all") || args[1].equalsIgnoreCase("*")) {
                target = new HashSet<>(plugin.getServer().getOnlinePlayers());
            } else {
                target = new HashSet<>(Collections.singleton(plugin.getServer().getPlayer(args[1])));
            }
            if (target == null || target.isEmpty()) {
                sender.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
            try {
                sound = Sound.valueOf(args[2].toUpperCase());
            } catch (IllegalArgumentException ex) {
                sender.sendMessage(LCC.t("&cInvalid sound!"));
                return;
            }
            // Positional volume and pitch still work, the options take priority
            float volume = 1.0F;
            if (args.length > 3)
                try {
                    volume = Float.parseFloat(args[3]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(LCC.t("&cInvalid volume level!"));
                    return;
                }
            float pitch = 1.0F;
            if (args.length > 4)
                try {
                    pitch = Float.parseFloat(args[4]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(LCC.t("&cInvalid pitch level!"));
                    return;
                }
            volume = (float) parsed.getDouble("volume", volume);
            pitch = (float) parsed.getDouble("pitch", pitch);
            for (Player t : target) {
                t.playSound(t.getEyeLocation(), sound, volume, pitch);
            }
            sender.sendMessage(LCC.t("&aSound played!"));
        } else if (args[0].equalsIgnoreCase("stop") && sender.hasPermission("essentials.sound.stop")) {
            Set<Player> target;
            if (args.length < 2) {
                sender.sendMessage(LCC.t("&c/" + label + " " + args[0] + " stop <player/all>"));
                return;
            }
            if (args[1].equalsIgnoreCase("all") || args[1].equalsIgnoreCase("*")) {
                target = new HashSet<>(plugin.getServer().getOnlinePlayers());
            } else {
                target = new HashSet<>(Collections.singleton(plugin.getServer().getPlayer(args[1])));
            }
            if (target == null || target.isEmpty()) {
                sender.sendMessage(LCC.t("&cPlayer not found!"));
                return;
            }
            try {
                for (Player t : target) {
                    try {
                        t.stopAllSounds();
                    } catch (LinkageError ex) {
                        // stopAllSounds is 1.17+, stopSound is 1.10+
                        for (Sound sound : Sound.values())
                            t.stopSound(sound);
                    }
                }
            } catch (Throwable ex) {
                sender.sendMessage(LCC.t("&cThis server version does not support stopping sounds! :/"));
                return;
            }
            sender.sendMessage(LCC.t("&aSound(s) stopped!"));
        }
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        return PARSER.complete(sender, args, (index, current) -> {
            if (index == 0) return Arrays.asList("play", "stop");
            else if (index == 1) {
                final List<String> list = new ArrayList<>();
                list.add("all");
                list.addAll(plugin.getServer().getOnlinePlayers()
                        .stream()
                        .filter(p -> ((Player) sender).canSee(p))
                        .map(Player::getName)
                        .filter(p -> p.toLowerCase().startsWith(current.toLowerCase()))
                        .collect(Collectors.toList()));
                return list;
            } else if (index == 2 && args[0].equalsIgnoreCase("play"))
                return Arrays.stream(Sound.values())
                        .map(Sound::name)
                        .filter(s -> s.toLowerCase().startsWith(current.toLowerCase()))
                        .collect(Collectors.toList());
            else return Collections.emptyList();
        });
    }

}
