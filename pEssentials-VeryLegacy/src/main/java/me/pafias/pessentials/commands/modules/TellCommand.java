package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.RandomUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;

public class TellCommand extends ICommand {

    // The console takes part in conversations too, under this id and name
    public static final UUID CONSOLE_ID = new UUID(0, 0);
    public static final String CONSOLE_NAME = "@Console";

    public TellCommand() {
        super("tell", null, "Private messaging", "/tell <player> <message>", "t", "whisper", "w", "message", "msg");
        privateMessagingPreview = plugin.getConfig().getBoolean("private_messaging_preview", false);
    }

    private final boolean privateMessagingPreview;

    // Who each player (or the console) last talked to, for /reply
    public final static Map<UUID, UUID> msg = new WeakHashMap<>();

    @Override
    public void commandHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(CC.t("&c/" + label + " <player> <message>"));
            return;
        }
        final Party from = Party.of(sender);
        final Party to;
        if (args[0].equalsIgnoreCase(CONSOLE_NAME) && sender.hasPermission("essentials.tell.console"))
            to = Party.console();
        else {
            final User target = plugin.getSM().getUserManager().getUser(args[0]);
            // Only if you can see them, accounting for vanish
            if (target == null || !RandomUtils.canSee(sender, target.getPlayer())) {
                sender.sendMessage(CC.t("&cPlayer not found!"));
                return;
            }
            to = new Party(target);
        }
        final StringBuilder sb = new StringBuilder();
        for (int i = 1; i < args.length; i++)
            sb.append(args[i]).append(" ");
        send(from, to, sb.toString());
    }

    /**
     * Sends a private message, telling the sender if they can't.
     *
     * @return whether the message was sent
     */
    static boolean send(Party from, Party to, String message) {
        if (to.isBlockingPMs() && !from.canBypass("essentials.msgtoggle.bypass")) {
            from.send(CC.t("&cThat player has private messages turned off."));
            return false;
        }
        if (to.hasListed(from, true) && !from.canBypass("essentials.block.bypass")) {
            from.send(CC.t("&cYou cannot message this player."));
            return false;
        }
        final boolean colorize = from.canBypass("essentials.tell.colorize");
        // Ignored players aren't told, their messages just don't arrive
        final boolean notIgnored = !to.hasListed(from, false) || from.canBypass("essentials.ignore.bypass");
        if (notIgnored) {
            to.send(format("&e[Tell] &c" + from.getName() + "&6: ", message, colorize));
            msg.put(to.getId(), from.getId());
        }
        from.send(format("&e[Tell] &c" + from.getName() + " &6-> &c" + to.getName() + "&6: ", message, colorize));
        msg.put(from.getId(), to.getId());
        if (to.isAfk())
            from.send(CC.t("&9&o" + to.getName() + " &7&ois AFK and may not respond."));

        final String spyMessage = format("&b&o[SocialSpy] &c&o" + from.getName() + " &6&o-> &c&o" + to.getName() + "&6&o: ",
                colorize ? "&o" + message : message, colorize);
        for (User spy : pEssentials.get().getSM().getUserManager().getUsers().values()) {
            if (spy.isSpyingDms() && spy != from.user && spy != to.user)
                spy.getPlayer().sendMessage(spyMessage);
        }
        return true;
    }

    // Colors the prefix, and the message too if the sender is allowed to use colors
    private static String format(String prefix, String message, boolean colorize) {
        return colorize ? CC.t(prefix + message) : CC.t(prefix) + message;
    }

    // Shows what the message will look like while typing it, when that's turned on
    static List<String> preview(boolean enabled, String[] words) {
        if (!enabled) return Collections.emptyList();
        final String message = RandomUtils.join(words, " ").trim();
        if (message.isEmpty()) return Collections.emptyList();
        return Collections.singletonList(CC.t("&7Preview: &f" + message));
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1)
            return RandomUtils.tabCompletePlayers(sender, args[0]);
        return preview(privateMessagingPreview, Arrays.copyOfRange(args, 1, args.length));
    }

    /**
     * One side of a private conversation: a player, or the console when user is null.
     */
    static final class Party {

        private final User user;

        Party(User user) {
            this.user = user;
        }

        static Party console() {
            return new Party(null);
        }

        static Party of(CommandSender sender) {
            return sender instanceof Player ? new Party(pEssentials.get().getSM().getUserManager().getUser((Player) sender)) : console();
        }

        /**
         * The other side of the last conversation, or null if they're gone.
         */
        static Party of(UUID id) {
            if (CONSOLE_ID.equals(id)) return console();
            final User user = pEssentials.get().getSM().getUserManager().getUser(id);
            return user == null ? null : new Party(user);
        }

        UUID getId() {
            return user == null ? CONSOLE_ID : user.getUUID();
        }

        String getName() {
            return user == null ? CONSOLE_NAME : user.getName();
        }

        Player getPlayer() {
            return user == null ? null : user.getPlayer();
        }

        void send(String message) {
            if (user == null)
                Bukkit.getConsoleSender().sendMessage(message);
            else
                user.getPlayer().sendMessage(message);
        }

        boolean isBlockingPMs() {
            return user != null && user.isBlockingPMs();
        }

        /**
         * Whether the other side is on this one's block list, or ignore list.
         */
        boolean hasListed(Party other, boolean blocking) {
            if (user == null) return false;
            return (blocking ? user.getBlocking() : user.getIgnoring()).contains(other.getName());
        }

        // The console can do everything
        boolean canBypass(String permission) {
            return user == null || user.getPlayer().hasPermission(permission);
        }

        boolean isAfk() {
            return user != null && user.isAfk();
        }
    }

}
