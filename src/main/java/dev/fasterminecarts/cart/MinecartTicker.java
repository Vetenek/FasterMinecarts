package dev.fasterminecarts.cart;

import org.bukkit.entity.Minecart;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.logging.Level;

public final class MinecartTicker implements Runnable {

    private final Plugin plugin;
    private final MinecartRegistry registry;
    private final CartPhysicsEngine engine;
    private BukkitTask task;

    public MinecartTicker(Plugin plugin, MinecartRegistry registry, CartPhysicsEngine engine) {
        this.plugin = plugin;
        this.registry = registry;
        this.engine = engine;
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this, 1L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void shutdown() {
        stop();
        for (CartTracker tracker : registry.snapshot()) {
            if (tracker.cart().isValid()) {
                engine.restoreVanilla(tracker);
            }
        }
        registry.clear();
    }

    @Override
    public void run() {
        for (CartTracker tracker : registry.snapshot()) {
            Minecart cart = tracker.cart();
            if (!cart.isValid()) {
                registry.untrack(cart);
                continue;
            }
            try {
                engine.process(tracker);
            } catch (RuntimeException exception) {
                registry.untrack(cart);
                plugin.getLogger().log(Level.WARNING, "Stopped managing minecart " + cart.getUniqueId() + " after an error", exception);
            }
        }
    }
}
