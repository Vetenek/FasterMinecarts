package dev.fasterminecarts.command;

import dev.fasterminecarts.cart.MinecartCategory;
import dev.fasterminecarts.config.ConfigManager;
import dev.fasterminecarts.config.PluginSettings;
import dev.fasterminecarts.config.PluginSettings.FeatureLimitSettings;
import dev.fasterminecarts.message.MessageService;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public final class InfoPrinter {

    private static final double TICKS_PER_SECOND = 20.0;

    private final ConfigManager configManager;
    private final MessageService messages;

    public InfoPrinter(ConfigManager configManager, MessageService messages) {
        this.configManager = configManager;
        this.messages = messages;
    }

    public void print(CommandSender sender) {
        PluginSettings settings = configManager.settings();
        messages.sendPlain(sender, "info-header");

        String worlds = settings.general().enabledWorlds().isEmpty()
                ? messages.template("value-all")
                : String.join(", ", new TreeSet<>(settings.general().enabledWorlds()));
        line(sender, "label-enabled-worlds", worlds);
        line(sender, "label-passenger-only", state(settings.general().passengerOnly()));
        line(sender, "label-slow-when-empty", state(settings.general().slowWhenEmpty()));

        messages.sendPlain(sender, "info-line",
                "label", messages.template("label-speed-limits"),
                "value", "");
        for (MinecartCategory category : MinecartCategory.values()) {
            messages.sendPlain(sender, "info-speed-line",
                    "category", category.configKey(),
                    "value", speed(settings.speed().limitFor(category)));
        }

        line(sender, "label-absolute-max", speed(settings.speed().absoluteMaxPerTick()));
        line(sender, "label-powered-rail-acceleration",
                number(settings.speed().poweredRailAccelerationPerTick() * TICKS_PER_SECOND * TICKS_PER_SECOND) + " b/s²");
        line(sender, "label-slopes", limitSummary(settings.slopes()));
        line(sender, "label-curves", limitSummary(settings.curves()));
        line(sender, "label-braking",
                number(settings.braking().decelerationPerTick() * TICKS_PER_SECOND * TICKS_PER_SECOND) + " b/s²");
        line(sender, "label-lookahead",
                state(settings.lookahead().enabled()) + " &7(" + settings.lookahead().maxBlocks() + ")");
        line(sender, "label-rail-hugging", state(settings.physics().railHugging()));
        line(sender, "label-block-modifiers", state(settings.blockModifiers().enabled()));

        Map<String, Double> sorted = new TreeMap<>();
        for (Map.Entry<Material, Double> entry : settings.blockModifiers().multipliers().entrySet()) {
            sorted.put(entry.getKey().name().toLowerCase(Locale.ROOT), entry.getValue());
        }
        for (Map.Entry<String, Double> entry : sorted.entrySet()) {
            messages.sendPlain(sender, "info-block-line",
                    "material", entry.getKey(),
                    "multiplier", number(entry.getValue()));
        }
    }

    private void line(CommandSender sender, String labelKey, String value) {
        messages.sendPlain(sender, "info-line", "label", messages.template(labelKey), "value", value);
    }

    private String limitSummary(FeatureLimitSettings limit) {
        return state(limit.enabled()) + " &7(" + speed(limit.maxSpeedPerTick()) + "&7)";
    }

    private String state(boolean enabled) {
        return messages.template(enabled ? "state-on" : "state-off");
    }

    private String speed(double perTick) {
        return number(perTick * TICKS_PER_SECOND) + " b/s";
    }

    private String number(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-9) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
