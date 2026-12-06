package dev.fasterminecarts.config;

import dev.fasterminecarts.cart.MinecartCategory;
import dev.fasterminecarts.config.PluginSettings.BlockModifierSettings;
import dev.fasterminecarts.config.PluginSettings.BrakingSettings;
import dev.fasterminecarts.config.PluginSettings.EffectDefinition;
import dev.fasterminecarts.config.PluginSettings.EffectSettings;
import dev.fasterminecarts.config.PluginSettings.FeatureLimitSettings;
import dev.fasterminecarts.config.PluginSettings.GeneralSettings;
import dev.fasterminecarts.config.PluginSettings.LookaheadSettings;
import dev.fasterminecarts.config.PluginSettings.MessageFormat;
import dev.fasterminecarts.config.PluginSettings.MessageSettings;
import dev.fasterminecarts.config.PluginSettings.PhysicsSettings;
import dev.fasterminecarts.config.PluginSettings.SpeedSettings;
import dev.fasterminecarts.config.PluginSettings.TrailDefinition;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public final class SettingsLoader {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final double TICKS_PER_SECOND_SQUARED = TICKS_PER_SECOND * TICKS_PER_SECOND;
    private static final double FALLBACK_SPEED = 8.0;

    private SettingsLoader() {
    }

    public static PluginSettings load(FileConfiguration config, Logger logger) {
        return new PluginSettings(
                loadGeneral(config),
                loadSpeed(config),
                loadPhysics(config),
                loadBraking(config),
                loadFeatureLimit(config, "slopes", 26.0),
                loadFeatureLimit(config, "curves", 14.0),
                new LookaheadSettings(
                        config.getBoolean("lookahead.enabled", true),
                        Math.max(1, config.getInt("lookahead.max-blocks", 24))),
                loadBlockModifiers(config, logger),
                loadEffects(config, logger),
                loadMessages(config));
    }

    private static GeneralSettings loadGeneral(FileConfiguration config) {
        Set<String> worlds = new HashSet<>();
        for (String name : config.getStringList("general.enabled-worlds")) {
            worlds.add(name.toLowerCase(Locale.ROOT));
        }
        return new GeneralSettings(
                Set.copyOf(worlds),
                config.getBoolean("general.passenger-only", false),
                config.getBoolean("general.slow-when-empty", false));
    }

    private static SpeedSettings loadSpeed(FileConfiguration config) {
        Map<MinecartCategory, Double> limits = new EnumMap<>(MinecartCategory.class);
        for (MinecartCategory category : MinecartCategory.values()) {
            double blocksPerSecond = config.getDouble("speed.max-blocks-per-second." + category.configKey(), FALLBACK_SPEED);
            limits.put(category, perTick(blocksPerSecond));
        }
        return new SpeedSettings(
                limits,
                perTick(config.getDouble("speed.absolute-max-blocks-per-second", 40.0)),
                perTickSquared(config.getDouble("speed.powered-rail-extra-acceleration", 20.0)),
                perTick(config.getDouble("speed.moving-threshold-blocks-per-second", 1.0)));
    }

    private static PhysicsSettings loadPhysics(FileConfiguration config) {
        return new PhysicsSettings(
                config.getBoolean("physics.align-velocity-to-rail", true),
                nonNegative(config.getDouble("physics.flying-velocity-multiplier", 0.95)),
                nonNegative(config.getDouble("physics.derailed-velocity-multiplier", 0.5)),
                config.getBoolean("physics.rail-hugging.enabled", true),
                Math.max(0, config.getInt("physics.rail-hugging.search-depth", 2)),
                Math.max(0, config.getInt("physics.rail-hugging.max-airborne-ticks", 6)),
                nonNegative(config.getDouble("physics.rail-hugging.max-snap-per-tick", 1.0)),
                nonNegative(config.getDouble("physics.downhill.attraction", 0.15)),
                nonNegative(config.getDouble("physics.downhill.max-downward-velocity", 0.6)));
    }

    private static BrakingSettings loadBraking(FileConfiguration config) {
        double deceleration = perTickSquared(config.getDouble("braking.deceleration-blocks-per-second-squared", 60.0));
        double safety = Math.min(1.0, Math.max(0.05, config.getDouble("braking.safety-factor", 0.75)));
        return new BrakingSettings(Math.max(0.001, deceleration), safety);
    }

    private static FeatureLimitSettings loadFeatureLimit(FileConfiguration config, String section, double fallback) {
        return new FeatureLimitSettings(
                config.getBoolean(section + ".enabled", true),
                perTick(config.getDouble(section + ".max-blocks-per-second", fallback)));
    }

    private static BlockModifierSettings loadBlockModifiers(FileConfiguration config, Logger logger) {
        Map<Material, Double> multipliers = new EnumMap<>(Material.class);
        ConfigurationSection section = config.getConfigurationSection("block-modifiers.materials");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                Material material = Material.matchMaterial(key);
                if (material == null || !material.isBlock() || material.isLegacy()) {
                    logger.warning("Ignoring block modifier '" + key + "': not a valid block.");
                    continue;
                }
                multipliers.put(material, nonNegative(section.getDouble(key, 1.0)));
            }
        }
        return new BlockModifierSettings(
                config.getBoolean("block-modifiers.enabled", true),
                multipliers,
                Math.max(1, config.getInt("block-modifiers.search-depth", 1)),
                perTickSquared(config.getDouble("block-modifiers.acceleration-blocks-per-second-squared", 40.0)));
    }

    private static EffectSettings loadEffects(FileConfiguration config, Logger logger) {
        return new EffectSettings(
                loadEffect(config, "effects.boost", logger),
                loadEffect(config, "effects.brake", logger),
                new TrailDefinition(
                        config.getBoolean("effects.speed-trail.enabled", true),
                        perTick(config.getDouble("effects.speed-trail.min-blocks-per-second", 20.0)),
                        parseParticle(config.getString("effects.speed-trail.particle", ""), logger),
                        Math.max(0, config.getInt("effects.speed-trail.particle-count", 1)),
                        Math.max(1, config.getInt("effects.speed-trail.interval-ticks", 2))));
    }

    private static EffectDefinition loadEffect(FileConfiguration config, String path, Logger logger) {
        String sound = config.getString(path + ".sound", "");
        return new EffectDefinition(
                config.getBoolean(path + ".enabled", true),
                sound == null ? "" : sound.trim(),
                (float) nonNegative(config.getDouble(path + ".volume", 1.0)),
                (float) nonNegative(config.getDouble(path + ".pitch", 1.0)),
                parseParticle(config.getString(path + ".particle", ""), logger),
                Math.max(0, config.getInt(path + ".particle-count", 0)));
    }

    private static Particle parseParticle(String name, Logger logger) {
        if (name == null || name.isBlank() || name.equalsIgnoreCase("none")) {
            return null;
        }
        try {
            Particle particle = Particle.valueOf(name.trim().toUpperCase(Locale.ROOT));
            if (particle.getDataType() != Void.class) {
                logger.warning("Particle '" + name + "' needs extra data and cannot be used for effects.");
                return null;
            }
            return particle;
        } catch (IllegalArgumentException exception) {
            logger.warning("Unknown particle '" + name + "' in config.yml.");
            return null;
        } catch (LinkageError error) {
            logger.warning("Particle '" + name + "' could not be resolved on this server version.");
            return null;
        }
    }

    private static MessageSettings loadMessages(FileConfiguration config) {
        Map<String, String> templates = new HashMap<>();
        Configuration defaults = config.getDefaults();
        if (defaults != null) {
            collectTemplates(defaults.getConfigurationSection("messages"), templates);
        }
        collectTemplates(config.getConfigurationSection("messages"), templates);
        MessageFormat format = parseFormat(config.getString("messages.format", "AUTO"));
        return new MessageSettings(templates.getOrDefault("prefix", ""), format, Map.copyOf(templates));
    }

    private static void collectTemplates(ConfigurationSection section, Map<String, String> templates) {
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            if (section.isString(key)) {
                templates.put(key, section.getString(key, ""));
            }
        }
    }

    private static MessageFormat parseFormat(String value) {
        try {
            return MessageFormat.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return MessageFormat.AUTO;
        }
    }

    private static double perTick(double blocksPerSecond) {
        return nonNegative(blocksPerSecond) / TICKS_PER_SECOND;
    }

    private static double perTickSquared(double blocksPerSecondSquared) {
        return nonNegative(blocksPerSecondSquared) / TICKS_PER_SECOND_SQUARED;
    }

    private static double nonNegative(double value) {
        return Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
    }
}
