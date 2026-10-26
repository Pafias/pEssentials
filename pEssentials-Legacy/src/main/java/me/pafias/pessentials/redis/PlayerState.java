package me.pafias.pessentials.redis;

import java.util.Set;
import java.util.UUID;

/**
 * What's remembered about a player between sessions.
 * mutedUntil is when their chat filter mute ends, or 0 if they aren't muted.
 */
public final class PlayerState {

    private final boolean vanished, frozen, staffchat, msgtoggle, socialspy;
    private final Set<UUID> blocking, ignoring;
    private final long mutedUntil;

    PlayerState(boolean vanished, boolean frozen, boolean staffchat, boolean msgtoggle, boolean socialspy, Set<UUID> blocking, Set<UUID> ignoring, long mutedUntil) {
        this.vanished = vanished;
        this.frozen = frozen;
        this.staffchat = staffchat;
        this.msgtoggle = msgtoggle;
        this.socialspy = socialspy;
        this.blocking = blocking;
        this.ignoring = ignoring;
        this.mutedUntil = mutedUntil;
    }

    public boolean vanished() {
        return vanished;
    }

    public boolean frozen() {
        return frozen;
    }

    public boolean staffchat() {
        return staffchat;
    }

    public boolean msgtoggle() {
        return msgtoggle;
    }

    public boolean socialspy() {
        return socialspy;
    }

    public Set<UUID> blocking() {
        return blocking;
    }

    public Set<UUID> ignoring() {
        return ignoring;
    }

    public long mutedUntil() {
        return mutedUntil;
    }

}
