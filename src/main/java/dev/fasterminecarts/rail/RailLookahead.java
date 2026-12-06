package dev.fasterminecarts.rail;

import dev.fasterminecarts.config.PluginSettings;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Rail;

public final class RailLookahead {

    private static final double MINIMUM_BRAKING = 0.001;
    private static final double ENTRY_DISTANCE_OFFSET = 0.5;

    public double allowedSpeed(Block startBlock, Rail.Shape startShape, BlockFace startExit, PluginSettings settings) {
        double limit = Double.POSITIVE_INFINITY;
        if (startExit == null) {
            return limit;
        }
        double braking = Math.max(
                MINIMUM_BRAKING,
                settings.braking().decelerationPerTick() * settings.braking().safetyFactor());
        Block block = startBlock;
        Rail.Shape shape = startShape;
        BlockFace direction = startExit;
        for (int step = 1; step <= settings.lookahead().maxBlocks(); step++) {
            RailPosition next = RailGeometry.follow(block, shape, direction);
            if (next == null) {
                break;
            }
            Rail.Shape nextShape = next.shape();
            double featureCap = SpeedLimits.featureCap(nextShape, settings);
            if (featureCap < Double.POSITIVE_INFINITY) {
                double distance = step - ENTRY_DISTANCE_OFFSET;
                limit = Math.min(limit, Math.sqrt(featureCap * featureCap + 2.0 * braking * distance));
            }
            BlockFace nextExit = RailGeometry.exitFace(nextShape, direction);
            if (nextExit == null) {
                break;
            }
            block = next.block();
            shape = nextShape;
            direction = nextExit;
        }
        return limit;
    }
}
