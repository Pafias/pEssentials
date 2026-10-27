package me.pafias.pessentials.redis;

import me.pafias.pessentials.pEssentials;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.Protocol;
import redis.clients.jedis.Response;

import javax.net.ssl.SSLSocketFactory;
import java.io.File;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Remembers player state in Redis. When Redis is disabled or unreachable every method quietly does nothing,
 * so callers never have to check.
 * <p>
 * Only what's turned on is stored: a flag that's off is deleted, and Redis drops empty hashes and sets by itself,
 * so players with nothing to remember take up no space and nothing needs to expire.
 */
public class RedisStore implements Listener {

    private static final String KEY_PREFIX = "pessentials:player:";
    private static final int TIMEOUT_MILLIS = 2000;

    public enum Flag {
        VANISHED("vanished"),
        FROZEN("frozen"),
        STAFFCHAT("staffchat"),
        MSGTOGGLE("msgtoggle"),
        SOCIALSPY("socialspy");

        private final String field;

        Flag(String field) {
            this.field = field;
        }
    }

    public enum PlayerList {
        BLOCKING("blocking"),
        IGNORING("ignoring");

        private final String suffix;

        PlayerList(String suffix) {
            this.suffix = suffix;
        }
    }

    private final Logger logger;
    // Volatile, as the chat filter saves mutes from the async chat thread
    private volatile JedisPool pool;
    // One thread, so writes reach Redis in the order they happened
    private volatile ExecutorService writer;

    // Loaded during login, off the main thread, and picked up once the player has joined
    private final Map<UUID, PlayerState> loaded = new ConcurrentHashMap<>();

    public RedisStore(pEssentials plugin) {
        logger = plugin.getLogger();
        final ConfigurationSection config = plugin.getConfig().getConfigurationSection("redis");
        if (config == null || !config.getBoolean("enabled")) return;

        final String host = config.getString("host", "localhost");
        final int port = config.getInt("port", 6379);
        final boolean tls = config.getBoolean("tls");
        final SSLSocketFactory socketFactory;
        try {
            socketFactory = tls ? RedisTls.socketFactory(caCert(plugin, config)) : null;
        } catch (Exception exception) {
            logger.warning("Couldn't set up TLS for Redis, continuing without Redis: " + reason(exception));
            return;
        }
        final JedisPool pool = new JedisPool(new JedisPoolConfig(), host, port, TIMEOUT_MILLIS, TIMEOUT_MILLIS,
                blankToNull(config.getString("username")), blankToNull(config.getString("password")), Protocol.DEFAULT_DATABASE, null,
                tls, socketFactory, tls ? RedisTls.parameters() : null, null);
        try (Jedis jedis = pool.getResource()) {
            jedis.ping();
        } catch (Exception exception) {
            logger.warning("Couldn't connect to Redis at " + host + ":" + port + ", continuing without it: " + reason(exception));
            pool.close();
            return;
        }

        this.pool = pool;
        writer = Executors.newSingleThreadExecutor(runnable -> new Thread(runnable, "pEssentials Redis writer"));
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        logger.info("Connected to Redis at " + host + ":" + port + (tls ? " over TLS" : ""));
    }

    public boolean isEnabled() {
        return pool != null;
    }

    /**
     * The state loaded for a player who is joining right now, or null if there is none.
     */
    public PlayerState getLoaded(UUID uuid) {
        return loaded.get(uuid);
    }

    /**
     * Reads a player's state straight from Redis. This blocks, so never call it on the main thread.
     *
     * @return the state, or null if Redis is disabled or couldn't be reached
     */
    public PlayerState load(UUID uuid) {
        final JedisPool pool = this.pool;
        if (pool == null) return null;
        try (Jedis jedis = pool.getResource()) {
            // Pipelined, so logging in waits on one round trip instead of four
            final Pipeline pipeline = jedis.pipelined();
            final Response<Map<String, String>> flags = pipeline.hgetAll(key(uuid));
            final Response<Set<String>> blocking = pipeline.smembers(key(uuid, PlayerList.BLOCKING.suffix));
            final Response<Set<String>> ignoring = pipeline.smembers(key(uuid, PlayerList.IGNORING.suffix));
            final Response<String> mutedUntil = pipeline.get(key(uuid, "muted"));
            pipeline.sync();
            return new PlayerState(
                    flags.get().containsKey(Flag.VANISHED.field),
                    flags.get().containsKey(Flag.FROZEN.field),
                    flags.get().containsKey(Flag.STAFFCHAT.field),
                    flags.get().containsKey(Flag.MSGTOGGLE.field),
                    flags.get().containsKey(Flag.SOCIALSPY.field),
                    toUUIDs(blocking.get()),
                    toUUIDs(ignoring.get()),
                    mutedUntil.get() == null ? 0 : Long.parseLong(mutedUntil.get())
            );
        } catch (Exception exception) {
            logger.warning("Couldn't load " + uuid + " from Redis: " + reason(exception));
            return null;
        }
    }

    public void setFlag(UUID uuid, Flag flag, boolean value) {
        write(jedis -> {
            if (value)
                jedis.hset(key(uuid), flag.field, "1");
            else
                jedis.hdel(key(uuid), flag.field);
        });
    }

    public void addToList(UUID uuid, PlayerList list, UUID other) {
        write(jedis -> jedis.sadd(key(uuid, list.suffix), other.toString()));
    }

    public void removeFromList(UUID uuid, PlayerList list, UUID other) {
        write(jedis -> jedis.srem(key(uuid, list.suffix), other.toString()));
    }

    public void setMutedUntil(UUID uuid, long mutedUntil) {
        final long remaining = mutedUntil - System.currentTimeMillis();
        if (remaining <= 0) return;
        // Expires together with the mute, so it never needs cleaning up
        write(jedis -> jedis.psetex(key(uuid, "muted"), remaining, String.valueOf(mutedUntil)));
    }

    private void write(Consumer<Jedis> action) {
        final JedisPool pool = this.pool;
        final ExecutorService writer = this.writer;
        if (pool == null || writer == null) return;
        try {
            writer.execute(() -> {
                try (Jedis jedis = pool.getResource()) {
                    action.accept(jedis);
                } catch (Exception exception) {
                    logger.warning("Couldn't save to Redis: " + reason(exception));
                }
            });
        } catch (RejectedExecutionException ignored) {
            // Shutting down, from another thread
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        final PlayerState state = load(event.getUniqueId());
        if (state != null)
            loaded.put(event.getUniqueId(), state);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        // Kicked before joining (full server, whitelist, ...), so they'll never be picked up
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED)
            loaded.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        loaded.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        if (pool == null) return;
        // Let pending writes finish, otherwise changes made right before a restart would be lost
        writer.shutdown();
        try {
            if (!writer.awaitTermination(5, TimeUnit.SECONDS))
                logger.warning("Some changes couldn't be saved to Redis in time");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        pool.close();
        pool = null;
    }

    private static String key(UUID uuid) {
        return KEY_PREFIX + uuid;
    }

    private static String key(UUID uuid, String suffix) {
        return KEY_PREFIX + uuid + ":" + suffix;
    }

    private static Set<UUID> toUUIDs(Set<String> ids) {
        final Set<UUID> uuids = new HashSet<>(ids.size());
        for (final String id : ids)
            uuids.add(UUID.fromString(id));
        return uuids;
    }

    // The pool wraps the actual problem, like a wrong password, in "Could not get a resource from the pool"
    private static String reason(Throwable exception) {
        while (exception.getCause() != null)
            exception = exception.getCause();
        return exception.getMessage();
    }

    private static File caCert(pEssentials plugin, ConfigurationSection config) {
        final String path = blankToNull(config.getString("tls_ca_cert"));
        if (path == null) return null;
        final File file = new File(path);
        return file.isAbsolute() ? file : new File(plugin.getDataFolder(), path);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

}
