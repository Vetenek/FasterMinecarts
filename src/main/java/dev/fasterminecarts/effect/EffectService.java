package dev.fasterminecarts.effect;

import dev.fasterminecarts.config.PluginSettings.EffectDefinition;
import dev.fasterminecarts.config.PluginSettings.TrailDefinition;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;

public final class EffectService {

    private static final double PARTICLE_HEIGHT_OFFSET = 0.3;
    private static final double PARTICLE_SPREAD_HORIZONTAL = 0.3;
    private static final double PARTICLE_SPREAD_VERTICAL = 0.1;
    private static final double PARTICLE_SPEED = 0.02;

    public void play(Location location, EffectDefinition effect) {
        if (!effect.enabled()) {
            return;
        }
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        if (!effect.sound().isBlank()) {
            world.playSound(location, effect.sound(), SoundCategory.NEUTRAL, effect.volume(), effect.pitch());
        }
        spawnParticles(world, location, effect.particle(), effect.particleCount());
    }

    public void trail(Location location, TrailDefinition trail) {
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        spawnParticles(world, location, trail.particle(), trail.particleCount());
    }

    private void spawnParticles(World world, Location location, Particle particle, int count) {
        if (particle == null || count <= 0) {
            return;
        }
        world.spawnParticle(
                particle,
                location.getX(),
                location.getY() + PARTICLE_HEIGHT_OFFSET,
                location.getZ(),
                count,
                PARTICLE_SPREAD_HORIZONTAL,
                PARTICLE_SPREAD_VERTICAL,
                PARTICLE_SPREAD_HORIZONTAL,
                PARTICLE_SPEED);
    }
}
