package me.pafias.pessentials.objects;

import com.destroystokyo.paper.profile.PlayerProfile;
import lombok.Getter;
import lombok.Setter;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.services.FreezeManager;
import me.pafias.pessentials.services.VanishManager;
import me.pafias.putils.CC;
import me.pafias.putils.Tasks;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Unmodifiable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class User implements Messageable {

    private final pEssentials plugin = pEssentials.get();
    private final VanishManager vanishManager = plugin.getSM().getVanishManager();
    private final FreezeManager freezeManager = plugin.getSM().getFreezeManager();


    @Getter
    private final Player player;
    private final UUID uuid;

    @Getter
    private final PersistentDataContainer dataContainer;

    public boolean movingEntity;
    public Location lastLocation;

    @Getter
    @Setter
    private boolean inStaffchat;

    private final PlayerProfile profile;
    private PlayerProfile newIdentity;
    private BukkitTask idTask;

    @Getter
    private BukkitTask freezeTask;

    @Setter
    @Getter
    private boolean blockingPMs;

    private final Set<UUID> blocking = new HashSet<>();
    private static final NamespacedKey BLOCKING_KEY =
            new NamespacedKey(pEssentials.get(), "blocking");

    private final Set<UUID> ignoring = new HashSet<>();
    private static final NamespacedKey IGNORING_KEY =
            new NamespacedKey(pEssentials.get(), "ignoring");

    @Getter
    @Setter
    private boolean spyingDms;

    public User(Player player) {
        this.player = player;
        this.uuid = player.getUniqueId();

        dataContainer = player.getPersistentDataContainer();

        loadUUIDs(BLOCKING_KEY, blocking);
        loadUUIDs(IGNORING_KEY, ignoring);

        profile = player.getPlayerProfile();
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

    public boolean isFrozen() {
        return freezeManager.getFrozenUsers().contains(player.getUniqueId());
    }

    public void setFrozen(boolean frozen) {
        if (freezeTask != null) {
            freezeTask.cancel();
            freezeTask = null;
        }

        if (!frozen) {
            freezeManager.removeFrozen(player);
            return;
        }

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
        ignoring.remove(uuid);
        saveUUIDs(IGNORING_KEY, ignoring);
        blocking.add(uuid);
        saveUUIDs(BLOCKING_KEY, blocking);
    }

    public void removeBlocking(UUID uuid) {
        blocking.remove(uuid);
        saveUUIDs(BLOCKING_KEY, blocking);
    }

    @Unmodifiable
    public Set<UUID> getIgnoring() {
        return ignoring;
    }

    public void addIgnoring(UUID uuid) {
        // Blocking and ignoring are mutually exclusive
        blocking.remove(uuid);
        saveUUIDs(BLOCKING_KEY, blocking);
        ignoring.add(uuid);
        saveUUIDs(IGNORING_KEY, ignoring);
    }

    public void removeIgnoring(UUID uuid) {
        ignoring.remove(uuid);
        saveUUIDs(IGNORING_KEY, ignoring);
    }

    private void loadUUIDs(NamespacedKey key, Set<UUID> set) {
        final String data = dataContainer.getOrDefault(key, PersistentDataType.STRING, "");
        if (!data.isBlank()) {
            for (String id : data.split(","))
                set.add(UUID.fromString(id));
        }
    }

    private void saveUUIDs(NamespacedKey key, Set<UUID> set) {
        if (set.isEmpty()) {
            dataContainer.remove(key);
            return;
        }
        final StringBuilder sb = new StringBuilder();
        for (final UUID id : set) {
            if (sb.length() > 0) sb.append(",");
            sb.append(id);
        }
        dataContainer.set(key, PersistentDataType.STRING, sb.toString());
    }

}
