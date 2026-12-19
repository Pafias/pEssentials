package me.pafias.pessentials.objects;

import com.destroystokyo.paper.profile.PlayerProfile;
import lombok.Getter;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.redis.RedisStore;
import me.pafias.pessentials.services.AfkManager;
import me.pafias.pessentials.services.FreezeManager;
import me.pafias.pessentials.services.VanishManager;
import me.pafias.putils.CC;
import me.pafias.putils.Tasks;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class User implements Messageable {

    private final pEssentials plugin = pEssentials.get();
    private final VanishManager vanishManager = plugin.getSM().getVanishManager();
    private final FreezeManager freezeManager = plugin.getSM().getFreezeManager();
    private final AfkManager afkManager = plugin.getSM().getAfkManager();
    private final RedisStore redisStore = plugin.getSM().getRedisStore();


    @Getter
    private final Player player;
    private final UUID uuid;

    public boolean movingEntity;
    public Location lastLocation;
    public UUID selectedEntity;

    @Getter
    private boolean inStaffchat;

    private final PlayerProfile profile;
    private PlayerProfile newIdentity;
    private BukkitTask idTask;

    @Getter
    private BukkitTask freezeTask;

    @Getter
    private boolean blockingPMs;

    // Where the lists are kept when Redis is off
    private static final NamespacedKey BLOCKING_KEY = new NamespacedKey(pEssentials.get(), "blocking");
    private static final NamespacedKey IGNORING_KEY = new NamespacedKey(pEssentials.get(), "ignoring");

    // Concurrent, as chat reads these from the async chat thread
    private final Set<UUID> blocking = ConcurrentHashMap.newKeySet();

    private final Set<UUID> ignoring = ConcurrentHashMap.newKeySet();

    @Getter
    private boolean spyingDms;

    public User(Player player) {
        this.player = player;
        this.uuid = player.getUniqueId();

        profile = player.getPlayerProfile();

        loadLocalList(BLOCKING_KEY, RedisStore.PlayerList.BLOCKING, blocking);
        loadLocalList(IGNORING_KEY, RedisStore.PlayerList.IGNORING, ignoring);
    }

    public UUID getUUID() {
        return uuid;
    }

    @Override
    public boolean isOnline() {
        return player.isOnline();
    }

    public String getName() {
        return newIdentity != null ? newIdentity.getName() : profile.getName();
    }

    @Override
    public void message(Component message) {
        player.sendMessage(message);
    }

    @Override
    public boolean isBlockingPMsFrom(Messageable sender) {
        if (!(sender instanceof User user)) return false;
        return blocking.contains(user.getUUID());
    }

    @Override
    public boolean isIgnoringPMsFrom(Messageable sender) {
        if (!(sender instanceof User user)) return false;
        return ignoring.contains(user.getUUID());
    }

    public String getRealName() {
        return profile.getName();
    }

    public PlayerProfile getOriginalGameProfile() {
        return profile;
    }

    public boolean hasIdentity() {
        return newIdentity != null;
    }

    public void setIdentity(PlayerProfile profile) {
        setIdentity(profile, false);
    }

    public void setIdentity(PlayerProfile profile, boolean silent) {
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
                player.sendActionBar(CC.t("&aCurrently disguised."));
            });
        }
        player.setPlayerProfile(profile);
        player.setDisplayName(profile.getName());
        plugin.getSM().getUserManager().updateNameIndex(uuid, oldName, getName());
    }

    public boolean isVanished() {
        return vanishManager.isVanished(player);
    }

    public boolean isFrozen() {
        return freezeManager.getFrozenUsers().contains(player.getUniqueId());
    }

    public boolean isAfk() {
        return afkManager.isAfk(player);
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
            player.sendActionBar(CC.t("&c&lYou are frozen! Do not log out."));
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

    @Unmodifiable
    public Set<UUID> getBlocking() {
        return blocking;
    }

    public void addBlocking(UUID uuid) {
        // Blocking and ignoring are mutually exclusive
        if (ignoring.remove(uuid))
            redisStore.removeFromList(this.uuid, RedisStore.PlayerList.IGNORING, uuid);
        blocking.add(uuid);
        redisStore.addToList(this.uuid, RedisStore.PlayerList.BLOCKING, uuid);
        saveLocalLists();
    }

    public void removeBlocking(UUID uuid) {
        blocking.remove(uuid);
        redisStore.removeFromList(this.uuid, RedisStore.PlayerList.BLOCKING, uuid);
        saveLocalLists();
    }

    @Unmodifiable
    public Set<UUID> getIgnoring() {
        return ignoring;
    }

    public void addIgnoring(UUID uuid) {
        // Blocking and ignoring are mutually exclusive
        if (blocking.remove(uuid))
            redisStore.removeFromList(this.uuid, RedisStore.PlayerList.BLOCKING, uuid);
        ignoring.add(uuid);
        redisStore.addToList(this.uuid, RedisStore.PlayerList.IGNORING, uuid);
        saveLocalLists();
    }

    public void removeIgnoring(UUID uuid) {
        ignoring.remove(uuid);
        redisStore.removeFromList(this.uuid, RedisStore.PlayerList.IGNORING, uuid);
        saveLocalLists();
    }

    /**
     * Reads a list saved in the player's own data. With Redis on it's moved there,
     * so lists from before Redis was turned on (or existed) aren't lost.
     */
    private void loadLocalList(NamespacedKey key, RedisStore.PlayerList list, Set<UUID> target) {
        final PersistentDataContainer data = player.getPersistentDataContainer();
        final String saved = data.get(key, PersistentDataType.STRING);
        if (saved == null || saved.isBlank()) return;
        for (final String id : saved.split(","))
            target.add(UUID.fromString(id));
        if (redisStore.isEnabled()) {
            target.forEach(id -> redisStore.addToList(uuid, list, id));
            data.remove(key);
        }
    }

    private void saveLocalLists() {
        if (redisStore.isEnabled()) return;
        saveLocalList(BLOCKING_KEY, blocking);
        saveLocalList(IGNORING_KEY, ignoring);
    }

    private void saveLocalList(NamespacedKey key, Set<UUID> list) {
        final PersistentDataContainer data = player.getPersistentDataContainer();
        if (list.isEmpty())
            data.remove(key);
        else
            data.set(key, PersistentDataType.STRING, list.stream().map(UUID::toString).collect(Collectors.joining(",")));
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
