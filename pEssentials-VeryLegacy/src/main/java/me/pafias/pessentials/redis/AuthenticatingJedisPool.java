package me.pafias.pessentials.redis;

import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.PooledObjectFactory;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPoolAbstract;
import redis.clients.jedis.Protocol;

import javax.net.ssl.SSLSocketFactory;

/**
 * A Jedis pool that can log in as a Redis 6+ ACL user. Jedis 3.1, the last version that runs on Java 7,
 * only knows how to send a password.
 */
final class AuthenticatingJedisPool extends JedisPoolAbstract {

    /**
     * @param socketFactory for connecting over TLS, or null to connect without it
     */
    AuthenticatingJedisPool(String host, int port, int timeoutMillis, String username, String password, SSLSocketFactory socketFactory) {
        super(new GenericObjectPoolConfig(), new Factory(host, port, timeoutMillis, username, password, socketFactory));
    }

    @Override
    public Jedis getResource() {
        final Jedis jedis = super.getResource();
        // So closing it hands it back to the pool instead of disconnecting
        jedis.setDataSource(this);
        return jedis;
    }

    private static final class Factory implements PooledObjectFactory<Jedis> {

        private final String host;
        private final int port;
        private final int timeoutMillis;
        private final String username;
        private final String password;
        private final SSLSocketFactory socketFactory;

        private Factory(String host, int port, int timeoutMillis, String username, String password, SSLSocketFactory socketFactory) {
            this.host = host;
            this.port = port;
            this.timeoutMillis = timeoutMillis;
            this.username = username;
            this.password = password;
            this.socketFactory = socketFactory;
        }

        @Override
        public PooledObject<Jedis> makeObject() {
            final Jedis jedis = new Jedis(host, port, timeoutMillis, socketFactory != null, socketFactory,
                    socketFactory != null ? RedisTls.parameters() : null, null);
            try {
                jedis.connect();
                if (username != null)
                    jedis.sendCommand(Protocol.Command.AUTH, username, password == null ? "" : password);
                else if (password != null)
                    jedis.auth(password);
            } catch (RuntimeException exception) {
                jedis.disconnect();
                throw exception;
            }
            return new DefaultPooledObject<>(jedis);
        }

        @Override
        public void destroyObject(PooledObject<Jedis> pooled) {
            final Jedis jedis = pooled.getObject();
            if (!jedis.isConnected()) return;
            try {
                jedis.quit();
            } catch (RuntimeException ignored) {
            }
            jedis.disconnect();
        }

        @Override
        public boolean validateObject(PooledObject<Jedis> pooled) {
            try {
                return "PONG".equals(pooled.getObject().ping());
            } catch (RuntimeException exception) {
                return false;
            }
        }

        @Override
        public void activateObject(PooledObject<Jedis> pooled) {
        }

        @Override
        public void passivateObject(PooledObject<Jedis> pooled) {
        }
    }

}
