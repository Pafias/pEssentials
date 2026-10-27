package me.pafias.pessentials.redis;

import me.pafias.pessentials.listeners.BadPeopleListener;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.JoinReminder;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.function.Consumer;

/**
 * Puts back what was remembered about a player when they join, and reminds them of anything that's still on.
 */
public class PlayerStateListener implements Listener {

    private final pEssentials plugin;
    private final BadPeopleListener badPeopleListener;

    public PlayerStateListener(pEssentials plugin, BadPeopleListener badPeopleListener) {
        this.plugin = plugin;
        this.badPeopleListener = badPeopleListener;
    }

    // LOWEST, so they're hidden before any other join handling sees them.
    // Everyone else is only sent their tab list entry and entity after the join event, so nothing leaks
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoinVanish(PlayerJoinEvent event) {
        final PlayerState state = plugin.getSM().getRedisStore().getLoaded(event.getPlayer().getUniqueId());
        if (state != null)
            restoreVanish(event.getPlayer(), state);
    }

    // NORMAL, so it runs after the user is created at LOW
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        final PlayerState state = plugin.getSM().getRedisStore().getLoaded(event.getPlayer().getUniqueId());
        if (state != null)
            restore(event.getPlayer(), state);
    }

    /**
     * For players who were already online when the plugin was (re)loaded, as they never went through a login.
     */
    public void restoreOnline() {
        final RedisStore store = plugin.getSM().getRedisStore();
        if (!store.isEnabled()) return;
        for (final Player player : plugin.getServer().getOnlinePlayers()) {
            Tasks.runAsync(() -> {
                final PlayerState state = store.load(player.getUniqueId());
                if (state != null)
                    Tasks.runSync(() -> {
                        if (player.isOnline()) {
                            restoreVanish(player, state);
                            restore(player, state);
                        }
                    });
            });
        }
    }

    private void restoreVanish(Player player, PlayerState state) {
        if (!state.vanished()) return;
        if (player.hasPermission("essentials.vanish")) {
            plugin.getSM().getVanishManager().vanish(player, true);
            JoinReminder.send(player, LCC.t("&6You are still vanished."));
        } else {
            plugin.getSM().getRedisStore().setFlag(player.getUniqueId(), RedisStore.Flag.VANISHED, false);
        }
    }

    private void restore(Player player, PlayerState state) {
        final User user = plugin.getSM().getUserManager().getUser(player);
        if (user == null) return;

        user.restoreLists(state.blocking(), state.ignoring());

        // Not when they're still frozen from earlier in this server's session, FreezeManager puts that back itself
        if (state.frozen() && user.getFreezeTask() == null) {
            user.setFrozen(true);
            JoinReminder.send(player, LCC.t("&cYou are still frozen. Do not log out."));
        }

        if (state.staffchat())
            restoreToggle(player, "essentials.staffchat", user::setInStaffchat, "&6Staff chat is still on.");
        if (state.socialspy())
            restoreToggle(player, "essentials.socialspy", user::setSpyingDms, "&6Social spy is still on.");
        if (state.msgtoggle())
            restoreToggle(player, "essentials.msgtoggle", user::setBlockingPMs, "&6Your private messages are still turned off.");

        badPeopleListener.restoreMute(player, state.mutedUntil());
    }

    private void restoreToggle(Player player, String permission, Consumer<Boolean> setter, String reminder) {
        // Someone who lost the permission while they were offline doesn't get the toggle back, and it's forgotten
        if (player.hasPermission(permission)) {
            setter.accept(true);
            JoinReminder.send(player, LCC.t(reminder));
        } else {
            setter.accept(false);
        }
    }

}
