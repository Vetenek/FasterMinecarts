package dev.fasterminecarts.config;

import org.bukkit.Material;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public final class ConfigManager {

    private static final String MATERIALS_PATH = "block-modifiers.materials";
    private static final String MATERIALS_PREFIX = MATERIALS_PATH + ".";

    private final JavaPlugin plugin;
    private PluginSettings settings;
    private int version;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        refresh();
    }

    public PluginSettings settings() {
        return settings;
    }

    public int version() {
        return version;
    }

    public SetResult set(String path, String rawValue) {
        if (!settablePaths().contains(path)) {
            return SetResult.unknownPath();
        }
        FileConfiguration config = plugin.getConfig();
        Object current = config.get(path);
        Object parsed = ValueParser.parse(current, rawValue);
        if (parsed == null) {
            return SetResult.invalidValue(ValueParser.expectationKey(current));
        }
        config.set(path, parsed);
        persist();
        return SetResult.success(ValueParser.display(parsed));
    }

    public void setBlockModifier(Material material, double multiplier) {
        FileConfiguration config = plugin.getConfig();
        removeMaterialKeys(material);
        config.set(MATERIALS_PREFIX + material.name(), multiplier);
        persist();
    }

    public boolean removeBlockModifier(Material material) {
        boolean removed = removeMaterialKeys(material);
        if (removed) {
            persist();
        }
        return removed;
    }

    public List<String> settablePaths() {
        FileConfiguration config = plugin.getConfig();
        Set<String> paths = new TreeSet<>();
        Configuration defaults = config.getDefaults();
        if (defaults != null) {
            for (String key : defaults.getKeys(true)) {
                if (!defaults.isConfigurationSection(key) && !key.startsWith(MATERIALS_PREFIX)) {
                    paths.add(key);
                }
            }
        }
        for (String key : config.getKeys(true)) {
            if (!config.isConfigurationSection(key)) {
                paths.add(key);
            }
        }
        return new ArrayList<>(paths);
    }

    public List<String> valueSuggestions(String path) {
        Object current = plugin.getConfig().get(path);
        if (current == null) {
            return List.of();
        }
        if (current instanceof Boolean) {
            return List.of("true", "false");
        }
        if (current instanceof List<?>) {
            return List.of("all");
        }
        return List.of(String.valueOf(current));
    }

    public List<String> configuredMaterialNames() {
        return settings.blockModifiers().multipliers().keySet().stream()
                .map(material -> material.name().toLowerCase(Locale.ROOT))
                .sorted()
                .toList();
    }

    private boolean removeMaterialKeys(Material material) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection(MATERIALS_PATH);
        if (section == null) {
            return false;
        }
        boolean removed = false;
        for (String key : new ArrayList<>(section.getKeys(false))) {
            if (Material.matchMaterial(key) == material) {
                section.set(key, null);
                removed = true;
            }
        }
        return removed;
    }

    private void persist() {
        plugin.saveConfig();
        refresh();
    }

    private void refresh() {
        settings = SettingsLoader.load(plugin.getConfig(), plugin.getLogger());
        version++;
    }
}
