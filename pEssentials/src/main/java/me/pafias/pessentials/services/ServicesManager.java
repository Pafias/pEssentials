package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.commands.CommandManager;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.redis.RedisStore;
import me.pafias.pessentials.util.PAPIExpansion;

@Getter
public class ServicesManager {

    private final pEssentials plugin;

    public ServicesManager(pEssentials plugin) {
        this.plugin = plugin;
    }

    public void onEnable() {
        // First, everything else saves through it
        redisStore = new RedisStore(plugin);
        commandManager = new CommandManager(plugin);
        userManager = new UserManager();
        vanishManager = new VanishManager(plugin);
        freezeManager = new FreezeManager(plugin);
        afkManager = new AfkManager(plugin);
        chatManager = new ChatManager(plugin);
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI"))
            papiExpansion = new PAPIExpansion(plugin);
    }

    public void onDisable() {
        try {
            if (papiExpansion != null)
                papiExpansion.unregister();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            afkManager.shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            freezeManager.shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            vanishManager.shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            userManager.shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        // Last, so it can finish saving whatever changed before the shutdown
        try {
            redisStore.shutdown();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private RedisStore redisStore;
    private CommandManager commandManager;
    private UserManager userManager;
    private VanishManager vanishManager;
    private FreezeManager freezeManager;
    private AfkManager afkManager;
    private ChatManager chatManager;
    private PAPIExpansion papiExpansion;

}
