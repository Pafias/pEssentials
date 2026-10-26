package me.pafias.pessentials.redis;

import java.util.Set;
import java.util.UUID;

/**
 * What's remembered about a player between sessions.
 *
 * @param mutedUntil when their chat filter mute ends, or 0 if they aren't muted
 */
public record PlayerState(
        boolean vanished,
        boolean frozen,
        boolean staffchat,
        boolean msgtoggle,
        boolean socialspy,
        Set<UUID> blocking,
        Set<UUID> ignoring,
        long mutedUntil
) {
}
