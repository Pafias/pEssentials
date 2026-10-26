package me.pafias.pessentials.objects;

import lombok.Getter;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.redis.RedisStore;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class User {

    private final RedisStore redisStore = pEssentials.get().getSM().getRedisStore();

    @Getter
    private final Player player;

    public boolean flyingEntity, movingEntity;
    public UUID selectedEntity;
    public Location lastLocation;

    @Getter
    private boolean inStaffchat;

    @Getter
    private boolean blockingPMs;

    // Names, and blocking and ignoring are mutually exclusive: blocked players are told they can't message you,
    // ignored ones aren't told anything. Concurrent, as chat reads these from the async chat thread
    private final Set<String> blocking = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    private final Set<String> ignoring = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    @Getter
    private boolean spyingDms;

    public Set<String> getBlocking() {
        return Collections.unmodifiableSet(blocking);
    }

    public void addBlocking(String name) {
        if (ignoring.remove(name))
            redisStore.removeFromList(getName(), RedisStore.PlayerList.IGNORING, name);
        blocking.add(name);
        redisStore.addToList(getName(), RedisStore.PlayerList.BLOCKING, name);
    }

    public void removeBlocking(String name) {
        blocking.remove(name);
        redisStore.removeFromList(getName(), RedisStore.PlayerList.BLOCKING, name);
    }

    public Set<String> getIgnoring() {
        return Collections.unmodifiableSet(ignoring);
    }

    public void addIgnoring(String name) {
        if (blocking.remove(name))
            redisStore.removeFromList(getName(), RedisStore.PlayerList.BLOCKING, name);
        ignoring.add(name);
        redisStore.addToList(getName(), RedisStore.PlayerList.IGNORING, name);
    }

    public void removeIgnoring(String name) {
        ignoring.remove(name);
        redisStore.removeFromList(getName(), RedisStore.PlayerList.IGNORING, name);
    }

    /**
     * Puts back the block and ignore lists remembered from an earlier session, without saving them again.
     */
    public void restoreLists(Set<String> blocking, Set<String> ignoring) {
        this.blocking.addAll(blocking);
        this.ignoring.addAll(ignoring);
    }

    public void setInStaffchat(boolean inStaffchat) {
        this.inStaffchat = inStaffchat;
        redisStore.setFlag(getName(), RedisStore.Flag.STAFFCHAT, inStaffchat);
    }

    public void setBlockingPMs(boolean blockingPMs) {
        this.blockingPMs = blockingPMs;
        redisStore.setFlag(getName(), RedisStore.Flag.MSGTOGGLE, blockingPMs);
    }

    public void setSpyingDms(boolean spyingDms) {
        this.spyingDms = spyingDms;
        redisStore.setFlag(getName(), RedisStore.Flag.SOCIALSPY, spyingDms);
    }

    public User(Player player) {
        this.player = player;
    }

    public UUID getUUID() {
        return this.player.getUniqueId();
    }

    public String getName() {
        return player.getName();
    }

    public void crash() {
        for (int i = 0; i < 500; i++)
            player.playEffect(player.getLocation(), Effect.CRIT, Integer.MAX_VALUE);
    }

    public boolean isVanished() {
        return pEssentials.get().getSM().getVanishManager().isVanished(player);
    }

    public boolean isAfk() {
        return pEssentials.get().getSM().getAfkManager().isAfk(player);
    }

    public boolean isFrozen() {
        return pEssentials.get().getSM().getFreezeManager().getFrozenUsers().contains(player.getUniqueId());
    }

    public void setFrozen(boolean frozen) {
        redisStore.setFlag(getName(), RedisStore.Flag.FROZEN, frozen);
        if (frozen)
            pEssentials.get().getSM().getFreezeManager().getFrozenUsers().add(player.getUniqueId());
        else
            pEssentials.get().getSM().getFreezeManager().getFrozenUsers().remove(player.getUniqueId());
    }

}
