package me.pafias.pessentials.tasks;

import me.pafias.pessentials.pEssentials;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.protocol.BasicHttpContext;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class AutoUpdaterTask extends BukkitRunnable {

    private final pEssentials plugin;

    public AutoUpdaterTask(pEssentials plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        try {
            try (final CloseableHttpClient closeableHttpClient = HttpClientBuilder.create().build()) {
                final HttpGet httpGet = new HttpGet();
                if (plugin.parseVersion() < 18)
                    httpGet.setURI(new URI("https://pafias.me/minecraft/pEssentials/legacy/pEssentials.jar"));
                else
                    httpGet.setURI(new URI("https://pafias.me/minecraft/pEssentials/latest/pEssentials.jar"));
                final HttpResponse httpResponse = closeableHttpClient.execute(httpGet, new BasicHttpContext());

                int statusCode = httpResponse.getStatusLine().getStatusCode();
                if (statusCode != 200 || httpResponse.getEntity() == null) {
                    plugin.getLogger().warning("Failed to check for updates. HTTP " + statusCode);
                    return;
                }

                final long latestSize = httpResponse.getEntity().getContentLength();
                if (latestSize < 0) {
                    plugin.getLogger().warning("Failed to check for updates. The server didn't say how big the latest version is.");
                    return;
                }

                final File tempJarFile = new File(plugin.getDataFolder(), "pEssentials_update.jar");
                final File jarFileOnPluginFolder = findPluginJar();
                if (!jarFileOnPluginFolder.isFile()) {
                    plugin.getLogger().warning("Failed to check for updates. Couldn't find the plugin jar at " + jarFileOnPluginFolder);
                    return;
                }

                if (jarFileOnPluginFolder.length() != latestSize) {
                    try (BufferedInputStream in = new BufferedInputStream(httpResponse.getEntity().getContent());
                         final FileOutputStream out = new FileOutputStream(tempJarFile)) {

                        final byte[] buffer = new byte[1024];
                        int count;
                        while ((count = in.read(buffer)) != -1) {
                            out.write(buffer, 0, count);
                        }
                    }

                    // A different size doesn't mean newer, e.g. a dev build, so check the version too
                    // The version of the jar in the plugins folder, not the one running: older updaters replaced
                    // Paper's remapped copy instead, so an outdated jar can still be in the plugins folder
                    final String jarVersion = readVersion(jarFileOnPluginFolder);
                    final String currentVersion = jarVersion != null ? jarVersion : plugin.getDescription().getVersion();
                    final String latestVersion = readVersion(tempJarFile);
                    if (latestVersion == null || compareVersions(latestVersion, currentVersion) <= 0) {
                        Files.deleteIfExists(tempJarFile.toPath());
                        if (latestVersion == null)
                            plugin.getLogger().warning("Failed to check for updates. Couldn't read the version of the latest release.");
                        else if (compareVersions(latestVersion, currentVersion) < 0)
                            plugin.getLogger().info("You have " + currentVersion + ", which is newer than the latest release (" + latestVersion + "). Not updating.");
                        return;
                    }
                    plugin.getLogger().info("Downloaded update " + latestVersion + " (currently installed: " + currentVersion + ").");

                    plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                        try {
                            Files.move(tempJarFile.toPath(), jarFileOnPluginFolder.toPath(), StandardCopyOption.REPLACE_EXISTING);
                            plugin.getLogger().info("Updated to the latest version successfully. Restarting server...");
                            Bukkit.shutdown();
                        } catch (IOException e) {
                            plugin.getLogger().severe("Failed to replace the old JAR file with the new one.");
                            e.printStackTrace();
                        }
                    }, 40);
                }
            }
        } catch (IOException | java.net.URISyntaxException ex) {
            plugin.getLogger().severe("Failed to check for updates.");
            ex.printStackTrace();
        }
    }

    /**
     * The plugin's jar in the plugins folder. Paper 1.20.5+ loads a remapped copy from plugins/.paper-remapped/,
     * so the code source points at that copy instead, and replacing it would never update the real jar.
     */
    private File findPluginJar() throws java.net.URISyntaxException {
        final File loaded = new File(plugin.getClass().getProtectionDomain().getCodeSource().getLocation().toURI());
        for (File dir = loaded.getParentFile(); dir != null; dir = dir.getParentFile()) {
            if (dir.getName().equals(".paper-remapped"))
                // The remapped copy keeps the original file name
                return new File(dir.getParentFile(), loaded.getName());
        }
        return loaded;
    }

    private String readVersion(File jar) {
        try (JarFile jarFile = new JarFile(jar)) {
            final JarEntry entry = jarFile.getJarEntry("plugin.yml");
            if (entry == null) return null;
            final StringBuilder content = new StringBuilder();
            try (Reader reader = new InputStreamReader(jarFile.getInputStream(entry), StandardCharsets.UTF_8)) {
                final char[] buffer = new char[1024];
                int count;
                while ((count = reader.read(buffer)) != -1)
                    content.append(buffer, 0, count);
            }
            // loadConfiguration(Reader) doesn't exist on old servers
            final YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(content.toString());
            return yaml.getString("version");
        } catch (IOException | InvalidConfigurationException ex) {
            return null;
        }
    }

    // Compares versions like 2.7.2 and 3.0 number by number, a missing number counts as 0
    private int compareVersions(String a, String b) {
        final String[] partsA = a.split("[.\\-]");
        final String[] partsB = b.split("[.\\-]");
        for (int i = 0; i < Math.max(partsA.length, partsB.length); i++) {
            final int numberA = i < partsA.length ? leadingNumber(partsA[i]) : 0;
            final int numberB = i < partsB.length ? leadingNumber(partsB[i]) : 0;
            if (numberA != numberB) return Integer.compare(numberA, numberB);
        }
        return 0;
    }

    private int leadingNumber(String part) {
        int end = 0;
        while (end < part.length() && Character.isDigit(part.charAt(end))) end++;
        return end == 0 ? 0 : Integer.parseInt(part.substring(0, end));
    }
}
