package me.pafias.pessentials.services;

import lombok.Getter;
import me.pafias.pessentials.objects.User;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class UserManager {

    @Getter
    private final Map<UUID, User> users = new HashMap<>();

    public User getUser(UUID uuid) {
        return users.get(uuid);
    }

    public User getUser(Player player) {
        return getUser(player.getUniqueId());
    }

    // An exact name always wins over a name that only starts with it
    public User getUser(String name) {
        final String lower = name.toLowerCase(Locale.ROOT).trim();
        User prefixMatch = null;
        for (final User u : users.values()) {
            final String userName = u.getName().toLowerCase(Locale.ROOT);
            if (userName.equals(lower))
                return u;
            if (prefixMatch == null && userName.startsWith(lower))
                prefixMatch = u;
        }
        return prefixMatch;
    }

    public void addUser(Player player) {
        users.put(player.getUniqueId(), new User(player));
    }

    public void removeUser(Player player) {
        users.remove(player.getUniqueId());
    }

}
