package dev.fasterminecarts.cart;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Minecart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MinecartRegistry {

    private final Map<UUID, CartTracker> trackers = new HashMap<>();

    public void track(Minecart cart) {
        trackers.computeIfAbsent(cart.getUniqueId(), id -> new CartTracker(cart));
    }

    public void untrack(Entity entity) {
        trackers.remove(entity.getUniqueId());
    }

    public List<CartTracker> snapshot() {
        return new ArrayList<>(trackers.values());
    }

    public void scanLoadedWorlds() {
        for (World world : Bukkit.getWorlds()) {
            for (Minecart cart : world.getEntitiesByClass(Minecart.class)) {
                track(cart);
            }
        }
    }

    public void clear() {
        trackers.clear();
    }
}
