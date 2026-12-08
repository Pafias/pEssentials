package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.commands.CommandManager;
import me.pafias.pessentials.pEssentials;
import me.pafias.pessentials.protocol.PacketManager;
import me.pafias.pessentials.redis.RedisStore;
import me.pafias.pessentials.util.PAPIExpansion;

@Getter
public class ServicesManager {

    public ServicesManager(pEssentials plugin) {
        // First, as everything else saves to it
        redisStore = new RedisStore(plugin);
        commandManager = new CommandManager(plugin);
        userManager = new UserManager();
        vanishManager = new VanishManager(plugin);
        freezeManager = new FreezeManager(plugin);
        afkManager = new AfkManager(plugin);
        chatManager = new ChatManager(plugin);
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI"))
            papiExpansion = new PAPIExpansion(userManager);
        // PacketManager is built on ProtocolLib, there's no packetevents for 1.6.4
        if (plugin.getServer().getPluginManager().isPluginEnabled("ProtocolLib"))
            packetManager = new PacketManager(plugin, vanishManager, userManager);
    }

    private PAPIExpansion papiExpansion;
    private final RedisStore redisStore;
    private final UserManager userManager;
    private final VanishManager vanishManager;
    private final FreezeManager freezeManager;
    private final AfkManager afkManager;
    private final ChatManager chatManager;
    private final CommandManager commandManager;
    private PacketManager packetManager;

}
