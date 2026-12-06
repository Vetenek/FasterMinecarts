package dev.fasterminecarts.rail;

import dev.fasterminecarts.config.PluginSettings;
import org.bukkit.block.data.Rail;

public final class SpeedLimits {

    private SpeedLimits() {
    }

    public static double featureCap(Rail.Shape shape, PluginSettings settings) {
        if (settings.curves().enabled() && RailGeometry.isCurve(shape)) {
            return settings.curves().maxSpeedPerTick();
        }
        if (settings.slopes().enabled() && RailGeometry.isAscending(shape)) {
            return settings.slopes().maxSpeedPerTick();
        }
        return Double.POSITIVE_INFINITY;
    }

    public static double lowestFeatureCap(PluginSettings settings) {
        double lowest = Double.POSITIVE_INFINITY;
        if (settings.curves().enabled()) {
            lowest = Math.min(lowest, settings.curves().maxSpeedPerTick());
        }
        if (settings.slopes().enabled()) {
            lowest = Math.min(lowest, settings.slopes().maxSpeedPerTick());
        }
        return lowest;
    }
}
