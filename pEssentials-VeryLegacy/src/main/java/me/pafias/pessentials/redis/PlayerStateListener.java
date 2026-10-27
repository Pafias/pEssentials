package me.pafias.pessentials.redis;

import me.pafias.pessentials.listeners.BadPeopleListener;
import me.pafias.pessentials.objects.User;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.util.CC;
import me.pafias.pessentials.util.JoinReminder;
import me.pafias.pessentials.util.Tasks;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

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
        final PlayerState state = plugin.getSM().getRedisStore().getLoaded(event.getPlayer().getName());
        if (state != null)
            restoreVanish(event.getPlayer(), state);
    }

    // The user already exists, it's created on login
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        final PlayerState state = plugin.getSM().getRedisStore().getLoaded(event.getPlayer().getName());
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
            Tasks.runAsync(new Runnable() {
                @Override
                public void run() {
                    final PlayerState state = store.load(player.getName());
                    if (state != null)
                        Tasks.runSync(new Runnable() {
                            @Override
                            public void run() {
                                if (player.isOnline()) {
                                    restoreVanish(player, state);
                                    restore(player, state);
                                }
                            }
                        });
                }
            });
        }
    }

    private void restoreVanish(Player player, PlayerState state) {
        if (!state.vanished()) return;
        if (player.hasPermission("essentials.vanish")) {
            plugin.getSM().getVanishManager().vanish(player, true);
            JoinReminder.send(player, CC.t("&6You are still vanished."));
        } else {
            plugin.getSM().getRedisStore().setFlag(player.getName(), RedisStore.Flag.VANISHED, false);
        }
    }

    private void restore(Player player, PlayerState state) {
        final User user = plugin.getSM().getUserManager().getUser(player);
        if (user == null) return;

        user.restoreLists(state.blocking(), state.ignoring());

        // Not when they're still frozen from earlier in this server's session, FreezeManager reminds them of that itself
        if (state.frozen() && !user.isFrozen()) {
            user.setFrozen(true);
            JoinReminder.send(player, CC.t("&cYou are still frozen. Do not log out."));
        }

        // Someone who lost the permission while they were offline doesn't get the toggle back, and it's forgotten
        if (state.staffchat())
            user.setInStaffchat(keepToggle(player, "essentials.staffchat", "&6Staff chat is still on."));
        if (state.socialspy())
            user.setSpyingDms(keepToggle(player, "essentials.socialspy", "&6Social spy is still on."));
        if (state.msgtoggle())
            user.setBlockingPMs(keepToggle(player, "essentials.msgtoggle", "&6Your private messages are still turned off."));

        badPeopleListener.restoreMute(player, state.mutedUntil());
    }

    private boolean keepToggle(Player player, String permission, String reminder) {
        if (!player.hasPermission(permission)) return false;
        JoinReminder.send(player, CC.t(reminder));
        return true;
    }

}
