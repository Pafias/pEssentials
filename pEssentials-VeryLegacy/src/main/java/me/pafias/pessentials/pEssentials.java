package me.pafias.pessentials;

import me.pafias.pessentials.listeners.*;
import me.pafias.pessentials.redis.PlayerStateListener;
import me.pafias.pessentials.services.ServicesManager;
import me.pafias.pessentials.tasks.AutoUpdaterTask;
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

        // Adds options that are new in this version to existing configs, like the other versions do
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
        plugin.reloadConfig();

        if (getConfig().getBoolean("auto_update", true))
            try {
                new AutoUpdaterTask(plugin).run();
            } catch (Throwable t) {
                getLogger().warning("Failed to check for updates.");
            }

        getServer().getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");

        servicesManager = new ServicesManager(plugin);

        register();

        for (Player p : getServer().getOnlinePlayers())
            servicesManager.getUserManager().addUser(p);
        playerStateListener.restoreOnline();
    }

    private void register() {
        PluginManager pm = getServer().getPluginManager();

        if (pm.isPluginEnabled("PlaceholderAPI"))
            servicesManager.getPapiExpansion().register();

        pm.registerEvents(new JoinQuitListener(plugin), plugin);
        pm.registerEvents(new TeleportListener(plugin), plugin);
        pm.registerEvents(new ChatListener(plugin), plugin);
        pm.registerEvents(new PingListener(plugin), plugin);
        pm.registerEvents(new SitListener(), plugin);
        final BadPeopleListener badPeopleListener = new BadPeopleListener(plugin);
        pm.registerEvents(badPeopleListener, plugin);
        playerStateListener = new PlayerStateListener(plugin, badPeopleListener);
        pm.registerEvents(playerStateListener, plugin);
        pm.registerEvents(new DmListener(), plugin);
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTasks(plugin);
        try {
            servicesManager.getPacketManager().shutdown();
        } catch (Throwable ignored) {
        }
        try {
            servicesManager.getAfkManager().shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            servicesManager.getVanishManager().shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            servicesManager.getFreezeManager().shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null)
            servicesManager.getPapiExpansion().unregister();
        // Last, so it can finish saving whatever changed before the shutdown
        servicesManager.getRedisStore().shutdown();
    }

    public double parseVersion() {
        String version = getServer().getBukkitVersion(); // 1.6.4-R2.1-SNAPSHOT
        String[] var = version.split("\\.", 2); // [1, 6.4-R2.1-SNAPSHOT]
        String[] var2 = var[1].split("-"); // [6.4, R2.1, SNAPSHOT]
        return Double.parseDouble(var2[0]); // 6.4
    }

}
