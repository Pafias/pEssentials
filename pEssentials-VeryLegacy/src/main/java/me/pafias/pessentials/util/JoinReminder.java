package me.pafias.pessentials.util;

import org.bukkit.entity.Player;

/**
 * Reminds players of something a moment after they join, so it comes after other plugins' join messages
 * (update notices, MOTDs, ...) instead of getting lost among them.
 */
public class JoinReminder {

    private static final long DELAY_TICKS = 40;

    public static void send(final Player player, final String message) {
        Tasks.runLaterSync(DELAY_TICKS, new Runnable() {
            @Override
            public void run() {
                if (player.isOnline())
                    player.sendMessage(message);
            }
        });
    }

}
