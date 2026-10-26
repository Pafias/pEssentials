package me.pafias.pessentials.objects;

import com.mojang.authlib.GameProfile;
import lombok.Getter;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.redis.RedisStore;
import me.pafias.pessentials.services.AfkManager;
import me.pafias.pessentials.services.FreezeManager;
import me.pafias.pessentials.services.VanishManager;
import me.pafias.pessentials.util.Reflection;
import me.pafias.putils.CC;
import me.pafias.putils.LCC;
import me.pafias.putils.Tasks;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class User implements Messageable {

    private final pEssentials plugin = pEssentials.get();
    private final VanishManager vanishManager = plugin.getSM().getVanishManager();
    private final FreezeManager freezeManager = plugin.getSM().getFreezeManager();
    private final AfkManager afkManager = plugin.getSM().getAfkManager();
    private final RedisStore redisStore = plugin.getSM().getRedisStore();

    @Getter
    private final Player player;
    private final UUID uuid;

    public boolean flyingEntity, movingEntity;
    public Location lastLocation;

    @Getter
    private boolean inStaffchat;

    private final GameProfile profile;
    private GameProfile newIdentity;
    private BukkitTask idTask;

    @Getter
    private BukkitTask freezeTask;

    @Getter
    private boolean blockingPMs;

    // Concurrent, as chat reads these from the async chat thread
    private final Set<UUID> blocking = ConcurrentHashMap.newKeySet();

    private final Set<UUID> ignoring = ConcurrentHashMap.newKeySet();

    @Getter
    private boolean spyingDms;

    public UUID selectedEntity;

    public User(Player player) {
        this.player = player;
        this.uuid = player.getUniqueId();

        profile = Reflection.getGameProfile(player);
    }

    public UUID getUUID() {
        return uuid;
    }

    public String getName() {
        if (newIdentity != null) return newIdentity.getName();
        return profile.getName();
    }

    @Override
    public boolean isOnline() {
        return player.isOnline();
    }

    @Override
    public void message(boolean colorize, String content) {
        if (colorize)
            try {
                player.sendMessage(CC.a(content));
            } catch (Throwable ex) {
                player.sendMessage(LCC.t(content));
            }
        else
            player.sendMessage(content);
    }

    @Override
    public boolean isBlockingPMsFrom(Messageable sender) {
        if (sender instanceof ConsoleUser) return false;
        return blocking.contains(((User) sender).getUUID());
    }

    @Override
    public boolean isIgnoringPMsFrom(Messageable sender) {
        if (!(sender instanceof User)) return false;
        return ignoring.contains(((User) sender).getUUID());
    }

    public String getRealName() {
        return profile.getName();
    }

    public GameProfile getOriginalGameProfile() {
        return profile;
    }

    public boolean hasIdentity() {
        return newIdentity != null;
    }

    public void setIdentity(GameProfile profile) {
        setIdentity(profile, false);
    }

    public void setIdentity(GameProfile profile, boolean silent) {
        final String oldName = getName();
        if (profile == this.profile) {
            this.newIdentity = null;
            if (idTask != null)
                idTask.cancel();
            idTask = null;
        } else {
            this.newIdentity = profile;
            if (idTask != null)
                idTask.cancel();
            idTask = silent ? null : Tasks.runRepeatingSync(2, 40, () -> {
                Reflection.sendActionbar(player, LCC.t(String.format("&aCurrently disguised. &6Name: &b%s", getName())));
            });
        }
        Reflection.setGameProfile(player, profile);
        hideAndShow();
        player.setDisplayName(profile.getName());
        plugin.getSM().getUserManager().updateNameIndex(uuid, oldName, getName());
    }

    private void hideAndShow() {
        Tasks.runSync(() -> plugin.getServer().getOnlinePlayers().forEach(p -> p.hidePlayer(player)));
        Tasks.runLaterSync(2, () -> plugin.getServer().getOnlinePlayers().forEach(p -> p.showPlayer(player)));
    }

    public void crash() {
        try {
            final Location location = player.getEyeLocation();
            for (int i = 0; i < 500; i++)
                player.spawnParticle(Particle.CRIT, location.getX(), location.getY(), location.getZ(), Integer.MAX_VALUE);
        } catch (Throwable e) {
            throw new IllegalStateException("This server version does not support this feature!", e);
        }
    }

    public boolean isVanished() {
        return vanishManager.isVanished(player);
    }

    @Override
    public boolean isAfk() {
        return afkManager.isAfk(player);
    }

    public boolean isFrozen() {
        return freezeManager.getFrozenUsers().contains(player.getUniqueId());
    }

    public void setFrozen(boolean frozen) {
        if (freezeTask != null) {
            freezeTask.cancel();
            freezeTask = null;
        }

        if (!frozen) {
            redisStore.setFlag(uuid, RedisStore.Flag.FROZEN, false);
            freezeManager.removeFrozen(player);
            return;
        }

        redisStore.setFlag(uuid, RedisStore.Flag.FROZEN, true);
        freezeManager.applyFrozen(player);
        freezeTask = Tasks.runRepeatingSync(0, 40, () -> {
            Reflection.sendActionbar(player, LCC.t("&c&lYou are frozen! Do not log out."));
        });
    }

    @Override
    public boolean canBypassBlock() {
        return player.hasPermission("essentials.block.bypass");
    }

    @Override
    public boolean canBypassIgnore() {
        return player.hasPermission("essentials.ignore.bypass");
    }

    @Override
    public boolean canBypassMsgtoggle() {
        return player.hasPermission("essentials.msgtoggle.bypass");
    }

    @Override
    public boolean canColorize() {
        return player.hasPermission("essentials.tell.colorize");
    }

    public Set<UUID> getBlocking() {
        return Collections.unmodifiableSet(blocking);
    }

    public void addBlocking(UUID uuid) {
        // Blocking and ignoring are mutually exclusive
        if (ignoring.remove(uuid))
            redisStore.removeFromList(this.uuid, RedisStore.PlayerList.IGNORING, uuid);
        blocking.add(uuid);
        redisStore.addToList(this.uuid, RedisStore.PlayerList.BLOCKING, uuid);
    }

    public void removeBlocking(UUID uuid) {
        blocking.remove(uuid);
        redisStore.removeFromList(this.uuid, RedisStore.PlayerList.BLOCKING, uuid);
    }

    public Set<UUID> getIgnoring() {
        return Collections.unmodifiableSet(ignoring);
    }

    public void addIgnoring(UUID uuid) {
        // Blocking and ignoring are mutually exclusive
        if (blocking.remove(uuid))
            redisStore.removeFromList(this.uuid, RedisStore.PlayerList.BLOCKING, uuid);
        ignoring.add(uuid);
        redisStore.addToList(this.uuid, RedisStore.PlayerList.IGNORING, uuid);
    }

    public void removeIgnoring(UUID uuid) {
        ignoring.remove(uuid);
        redisStore.removeFromList(this.uuid, RedisStore.PlayerList.IGNORING, uuid);
    }

    public void setInStaffchat(boolean inStaffchat) {
        this.inStaffchat = inStaffchat;
        redisStore.setFlag(uuid, RedisStore.Flag.STAFFCHAT, inStaffchat);
    }

    public void setBlockingPMs(boolean blockingPMs) {
        this.blockingPMs = blockingPMs;
        redisStore.setFlag(uuid, RedisStore.Flag.MSGTOGGLE, blockingPMs);
    }

    public void setSpyingDms(boolean spyingDms) {
        this.spyingDms = spyingDms;
        redisStore.setFlag(uuid, RedisStore.Flag.SOCIALSPY, spyingDms);
    }

    /**
     * Puts back the block and ignore lists remembered from an earlier session, without saving them again.
     */
    public void restoreLists(Set<UUID> blocking, Set<UUID> ignoring) {
        this.blocking.addAll(blocking);
        this.ignoring.addAll(ignoring);
    }

}
