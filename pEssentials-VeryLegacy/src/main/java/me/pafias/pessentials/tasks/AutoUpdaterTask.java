package me.pafias.pessentials.tasks;

import me.pafias.pessentials.pEssentials;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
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
            URL url = new java.net.URL("https://pafias.me/minecraft/pEssentials/verylegacy/pEssentials.jar");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.connect();

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                final File tempJarFile = new File(plugin.getDataFolder(), "pEssentials_update.jar");
                final File jarFileOnPluginFolder = new File(plugin.getClass().getProtectionDomain().getCodeSource().getLocation().toURI());

                int contentLength = connection.getContentLength();
                if (contentLength < 0) {
                    plugin.getLogger().warning("Failed to check for updates. The server didn't say how big the latest version is.");
                } else if (jarFileOnPluginFolder.length() != contentLength) {
                    try (BufferedInputStream in = new BufferedInputStream(connection.getInputStream());
                         FileOutputStream out = new FileOutputStream(tempJarFile)) {

                        final byte[] buffer = new byte[1024];
                        int count;
                        while ((count = in.read(buffer)) != -1) {
                            out.write(buffer, 0, count);
                        }
                    }

                    // A different size doesn't mean newer, e.g. a dev build, so check the version too
                    final String currentVersion = plugin.getDescription().getVersion();
                    final String latestVersion = readVersion(tempJarFile);
                    if (latestVersion == null || compareVersions(latestVersion, currentVersion) <= 0) {
                        Files.deleteIfExists(tempJarFile.toPath());
                        if (latestVersion == null)
                            plugin.getLogger().warning("Failed to check for updates. Couldn't read the version of the latest release.");
                        else if (compareVersions(latestVersion, currentVersion) < 0)
                            plugin.getLogger().info("You are running " + currentVersion + ", which is newer than the latest release (" + latestVersion + "). Not updating.");
                    } else {
                        plugin.getLogger().info("Downloaded update " + latestVersion + " (currently running " + currentVersion + ").");

                        plugin.getServer().getScheduler().runTaskLater(plugin, new BukkitRunnable() {
                            @Override
                            public void run() {
                                try {
                                    Files.move(tempJarFile.toPath(), jarFileOnPluginFolder.toPath(), StandardCopyOption.REPLACE_EXISTING);
                                    plugin.getLogger().info("Updated to the latest version successfully. Restarting server...");
                                    Bukkit.shutdown();
                                } catch (IOException e) {
                                    plugin.getLogger().severe("Failed to replace the old JAR file with the new one.");
                                    e.printStackTrace();
                                }
                            }
                        }, 40);
                    }
                }
            } else {
                plugin.getLogger().severe("Failed to check for updates. HTTP response code: " + responseCode);
            }
            connection.disconnect();
        } catch (IOException | URISyntaxException ex) {
            plugin.getLogger().severe("Failed to check for updates.");
            ex.printStackTrace();
        }
    }

    private String readVersion(File jar) {
        try (JarFile jarFile = new JarFile(jar)) {
            final JarEntry entry = jarFile.getJarEntry("plugin.yml");
            if (entry == null) return null;
            final StringBuilder content = new StringBuilder();
            try (Reader reader = new InputStreamReader(jarFile.getInputStream(entry), "UTF-8")) {
                final char[] buffer = new char[1024];
                int count;
                while ((count = reader.read(buffer)) != -1)
                    content.append(buffer, 0, count);
            }
            final YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(content.toString());
            return yaml.getString("version");
        } catch (IOException | InvalidConfigurationException ex) {
            return null;
        }
    }

    // Compares versions like 1.0 and 1.1-SNAPSHOT number by number, a missing number counts as 0
    private int compareVersions(String a, String b) {
        final String[] partsA = a.split("[.\\-]");
        final String[] partsB = b.split("[.\\-]");
        for (int i = 0; i < Math.max(partsA.length, partsB.length); i++) {
            final int numberA = i < partsA.length ? leadingNumber(partsA[i]) : 0;
            final int numberB = i < partsB.length ? leadingNumber(partsB[i]) : 0;
            if (numberA != numberB) return numberA < numberB ? -1 : 1;
        }
        return 0;
    }

    private int leadingNumber(String part) {
        int end = 0;
        while (end < part.length() && Character.isDigit(part.charAt(end))) end++;
        return end == 0 ? 0 : Integer.parseInt(part.substring(0, end));
    }
}
