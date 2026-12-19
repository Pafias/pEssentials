package me.pafias.pessentials;

import me.pafias.pessentials.listeners.*;
import me.pafias.pessentials.redis.PlayerStateListener;
import me.pafias.pessentials.services.ServicesManager;
import me.pafias.pessentials.tasks.AutoUpdaterTask;
import me.pafias.putils.pUtils;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class pEssentials extends JavaPlugin {

    private static pEssentials plugin;

    public static pEssentials get() {
        return plugin;
    }

    private ServicesManager servicesManager;
    private PlayerStateListener playerStateListener;

    public ServicesManager getSM() {
        return servicesManager;
    }

    @Override
    public void onEnable() {
        plugin = this;
        pUtils.setPlugin(this);

        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
        plugin.reloadConfig();

        if (getConfig().getBoolean("auto_update"))
            try {
                new AutoUpdaterTask(plugin).run();
            } catch (Throwable ex) {
                ex.printStackTrace();
            }

        getServer().getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");

        servicesManager = new ServicesManager(plugin);

        register();

        for (Player online : getServer().getOnlinePlayers()) {
            if (!online.hasMetadata("NPC"))
                servicesManager.getUserManager().addUser(online);
        }
        playerStateListener.restoreOnline();
    }

    private void register() {
        PluginManager pm = getServer().getPluginManager();

        if (pm.isPluginEnabled("PlaceholderAPI"))
            servicesManager.getPapiExpansion().register();

        pm.registerEvents(new JoinQuitListener(plugin), plugin);
        if (pm.isPluginEnabled("packetevents")) {
            pm.registerEvents(new FlyListener_PE(plugin), plugin);
            pm.registerEvents(new MoveListener_PE(plugin), plugin);
        } else if (pm.isPluginEnabled("ProtocolLib")) {
            pm.registerEvents(new FlyListener_PL(plugin), plugin);
            pm.registerEvents(new MoveListener_PL(plugin), plugin);
        }
        pm.registerEvents(new TeleportListener(servicesManager.getUserManager()), plugin);
        pm.registerEvents(new ChatListener(plugin, servicesManager.getUserManager()), plugin);
        pm.registerEvents(new PingListener(plugin), plugin);
        pm.registerEvents(new SitListener(), plugin);
        final BadPeopleListener badPeopleListener = new BadPeopleListener(plugin);
        pm.registerEvents(badPeopleListener, plugin);
        playerStateListener = new PlayerStateListener(plugin, badPeopleListener);
        pm.registerEvents(playerStateListener, plugin);
        pm.registerEvents(new DmListener(servicesManager.getUserManager()), plugin);
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTasks(plugin);
        if (servicesManager != null)
            servicesManager.onDisable();
    }

    /**
     * The Minecraft version without the leading "1.", so 12.2 for 1.12.2. Versions since 26.1 don't have one, so those are 26.1 and up.
     */
    public double parseVersion() {
        String version;
        try {
            version = getServer().getMinecraftVersion(); // 1.12.2
        } catch (Throwable t) {
            version = getServer().getBukkitVersion().split("-")[0]; // 1.12.2-R0.1-SNAPSHOT
        }
        final String[] parts = version.split("\\."); // [1, 12, 2]
        if (!parts[0].equals("1"))
            return Double.parseDouble(parts[0] + "." + parts[1]); // 26.1
        return Double.parseDouble(parts[1] + (parts.length > 2 ? "." + parts[2] : "")); // 12.2
    }

}
