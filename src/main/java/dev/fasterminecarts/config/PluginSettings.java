package dev.fasterminecarts.config;

import dev.fasterminecarts.cart.MinecartCategory;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record PluginSettings(
        GeneralSettings general,
        SpeedSettings speed,
        PhysicsSettings physics,
        BrakingSettings braking,
        FeatureLimitSettings slopes,
        FeatureLimitSettings curves,
        LookaheadSettings lookahead,
        BlockModifierSettings blockModifiers,
        EffectSettings effects,
        MessageSettings messages) {

    public record GeneralSettings(Set<String> enabledWorlds, boolean passengerOnly, boolean slowWhenEmpty) {

        public boolean allowsWorld(World world) {
            return enabledWorlds.isEmpty() || enabledWorlds.contains(world.getName().toLowerCase(Locale.ROOT));
        }
    }

    public record SpeedSettings(
            Map<MinecartCategory, Double> limitsPerTick,
            double absoluteMaxPerTick,
            double poweredRailAccelerationPerTick,
            double movingThresholdPerTick) {

        public double limitFor(MinecartCategory category) {
            return Math.min(limitsPerTick.getOrDefault(category, absoluteMaxPerTick), absoluteMaxPerTick);
        }
    }

    public record PhysicsSettings(
            boolean alignVelocityToRail,
            double flyingVelocityMultiplier,
            double derailedVelocityMultiplier,
            boolean railHugging,
            int railHuggingSearchDepth,
            int railHuggingMaxAirborneTicks,
            double railHuggingMaxSnapPerTick,
            double downhillAttraction,
            double downhillMaxDownwardVelocity) {
    }

    public record BrakingSettings(double decelerationPerTick, double safetyFactor) {
    }

    public record FeatureLimitSettings(boolean enabled, double maxSpeedPerTick) {
    }

    public record LookaheadSettings(boolean enabled, int maxBlocks) {
    }

    public record BlockModifierSettings(
            boolean enabled,
            Map<Material, Double> multipliers,
            int searchDepth,
            double accelerationPerTick) {
    }

    public record EffectDefinition(
            boolean enabled,
            String sound,
            float volume,
            float pitch,
            Particle particle,
            int particleCount) {
    }

    public record TrailDefinition(
            boolean enabled,
            double minSpeedPerTick,
            Particle particle,
            int particleCount,
            int intervalTicks) {
    }

    public record EffectSettings(EffectDefinition boost, EffectDefinition brake, TrailDefinition trail) {
    }

    public enum MessageFormat {
        AUTO,
        MINIMESSAGE,
        LEGACY
    }

    public record MessageSettings(String prefix, MessageFormat format, Map<String, String> templates) {

        public String template(String key) {
            return templates.getOrDefault(key, key);
        }
    }
}
