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
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.Response;

import javax.net.ssl.SSLSocketFactory;
import java.io.File;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Remembers player state in Redis. When Redis is disabled or unreachable every method quietly does nothing,
 * so callers never have to check.
 * <p>
 * Players are stored by name: 1.6 has no UUID before a player logs in, and its UUIDs aren't the same across servers.
 * <p>
 * Only what's turned on is stored: a flag that's off is deleted, and Redis drops empty hashes and sets by itself,
 * so players with nothing to remember take up no space and nothing needs to expire.
 */
public class RedisStore implements Listener {

    private static final String KEY_PREFIX = "pessentials:name:";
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

    private interface Write {
        void run(Jedis jedis);
    }

    private final Logger logger;
    // Volatile, as chat and logins use these off the main thread
    private volatile AuthenticatingJedisPool pool;
    // One thread, so writes reach Redis in the order they happened
    private volatile ExecutorService writer;

    // Loaded during login, off the main thread, and picked up once the player has joined
    private final Map<String, PlayerState> loaded = new ConcurrentHashMap<>();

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
        final AuthenticatingJedisPool pool = new AuthenticatingJedisPool(host, port, TIMEOUT_MILLIS,
                blankToNull(config.getString("username")), blankToNull(config.getString("password")), socketFactory);
        try (Jedis jedis = pool.getResource()) {
            jedis.ping();
        } catch (Exception exception) {
            logger.warning("Couldn't connect to Redis at " + host + ":" + port + ", continuing without it: " + reason(exception));
            pool.close();
            return;
        }

        this.pool = pool;
        writer = Executors.newSingleThreadExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                return new Thread(runnable, "pEssentials Redis writer");
            }
        });
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        logger.info("Connected to Redis at " + host + ":" + port + (tls ? " over TLS" : ""));
    }

    public boolean isEnabled() {
        return pool != null;
    }

    /**
     * The state loaded for a player who is joining right now, or null if there is none.
     */
    public PlayerState getLoaded(String name) {
        return loaded.get(normalize(name));
    }

    /**
     * Reads a player's state straight from Redis. This blocks, so never call it on the main thread.
     *
     * @return the state, or null if Redis is disabled or couldn't be reached
     */
    public PlayerState load(String name) {
        final AuthenticatingJedisPool pool = this.pool;
        if (pool == null) return null;
        try (Jedis jedis = pool.getResource()) {
            // Pipelined, so logging in waits on one round trip instead of four
            final Pipeline pipeline = jedis.pipelined();
            final Response<Map<String, String>> flags = pipeline.hgetAll(key(name));
            final Response<Set<String>> blocking = pipeline.smembers(key(name, PlayerList.BLOCKING.suffix));
            final Response<Set<String>> ignoring = pipeline.smembers(key(name, PlayerList.IGNORING.suffix));
            final Response<String> mutedUntil = pipeline.get(key(name, "muted"));
            pipeline.sync();
            return new PlayerState(
                    flags.get().containsKey(Flag.VANISHED.field),
                    flags.get().containsKey(Flag.FROZEN.field),
                    flags.get().containsKey(Flag.STAFFCHAT.field),
                    flags.get().containsKey(Flag.MSGTOGGLE.field),
                    flags.get().containsKey(Flag.SOCIALSPY.field),
                    blocking.get(),
                    ignoring.get(),
                    mutedUntil.get() == null ? 0 : Long.parseLong(mutedUntil.get())
            );
        } catch (Exception exception) {
            logger.warning("Couldn't load " + name + " from Redis: " + reason(exception));
            return null;
        }
    }

    public void setFlag(final String name, final Flag flag, final boolean value) {
        write(new Write() {
            @Override
            public void run(Jedis jedis) {
                if (value)
                    jedis.hset(key(name), flag.field, "1");
                else
                    jedis.hdel(key(name), flag.field);
            }
        });
    }

    public void addToList(final String name, final PlayerList list, final String other) {
        write(new Write() {
            @Override
            public void run(Jedis jedis) {
                jedis.sadd(key(name, list.suffix), other);
            }
        });
    }

    public void removeFromList(final String name, final PlayerList list, final String other) {
        write(new Write() {
            @Override
            public void run(Jedis jedis) {
                jedis.srem(key(name, list.suffix), other);
            }
        });
    }

    public void setMutedUntil(final String name, final long mutedUntil) {
        final long remaining = mutedUntil - System.currentTimeMillis();
        if (remaining <= 0) return;
        // Expires together with the mute, so it never needs cleaning up
        write(new Write() {
            @Override
            public void run(Jedis jedis) {
                jedis.psetex(key(name, "muted"), remaining, String.valueOf(mutedUntil));
            }
        });
    }

    private void write(final Write action) {
        final AuthenticatingJedisPool pool = this.pool;
        final ExecutorService writer = this.writer;
        if (pool == null || writer == null) return;
        try {
            writer.execute(new Runnable() {
                @Override
                public void run() {
                    try (Jedis jedis = pool.getResource()) {
                        action.run(jedis);
                    } catch (Exception exception) {
                        logger.warning("Couldn't save to Redis: " + reason(exception));
                    }
                }
            });
        } catch (RejectedExecutionException ignored) {
            // Shutting down, from another thread
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        final PlayerState state = load(event.getName());
        if (state != null)
            loaded.put(normalize(event.getName()), state);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        // Kicked before joining (full server, whitelist, ...), so they'll never be picked up
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED)
            loaded.remove(normalize(event.getPlayer().getName()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        loaded.remove(normalize(event.getPlayer().getName()));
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

    // Names are case insensitive in Minecraft
    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private static String key(String name) {
        return KEY_PREFIX + normalize(name);
    }

    private static String key(String name, String suffix) {
        return KEY_PREFIX + normalize(name) + ":" + suffix;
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
        return value == null || value.trim().isEmpty() ? null : value;
    }

}
