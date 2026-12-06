package dev.fasterminecarts.cart;

import dev.fasterminecarts.config.PluginSettings.BlockModifierSettings;
import dev.fasterminecarts.rail.RailGeometry;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

public final class BlockModifierService {

    private static final double SAMPLE_STEP = 0.5;
    private static final double MAX_SWEEP_DISTANCE = 8.0;

    public ModifierSample sample(Location from, Location to, BlockModifierSettings settings) {
        if (settings.multipliers().isEmpty()) {
            return ModifierSample.NONE;
        }
        World world = to.getWorld();
        Location origin = isSweepable(from, to) ? from : null;
        int steps = origin == null ? 1 : Math.max(1, (int) Math.ceil(origin.distance(to) / SAMPLE_STEP));
        ModifierSample best = ModifierSample.NONE;
        long previousKey = Long.MIN_VALUE;
        for (int step = 1; step <= steps; step++) {
            double progress = (double) step / steps;
            double x = origin == null ? to.getX() : origin.getX() + (to.getX() - origin.getX()) * progress;
            double y = origin == null ? to.getY() : origin.getY() + (to.getY() - origin.getY()) * progress;
            double z = origin == null ? to.getZ() : origin.getZ() + (to.getZ() - origin.getZ()) * progress;
            int blockX = (int) Math.floor(x);
            int blockY = (int) Math.floor(y);
            int blockZ = (int) Math.floor(z);
            long key = ((long) blockX * 31L + blockY) * 31L + blockZ;
            if (key == previousKey) {
                continue;
            }
            previousKey = key;
            ModifierSample candidate = sampleAt(world, blockX, blockY, blockZ, settings);
            if (candidate.deviation() > best.deviation()) {
                best = candidate;
            }
        }
        return best;
    }

    private boolean isSweepable(Location from, Location to) {
        return from != null
                && from.getWorld() == to.getWorld()
                && from.distanceSquared(to) <= MAX_SWEEP_DISTANCE * MAX_SWEEP_DISTANCE;
    }

    private ModifierSample sampleAt(World world, int x, int y, int z, BlockModifierSettings settings) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return ModifierSample.NONE;
        }
        Block block = world.getBlockAt(x, y, z);
        Block railBlock = locateRailBlock(block);
        if (railBlock == null) {
            return ModifierSample.NONE;
        }
        for (int depth = 1; depth <= settings.searchDepth(); depth++) {
            Material material = railBlock.getRelative(0, -depth, 0).getType();
            Double multiplier = settings.multipliers().get(material);
            if (multiplier != null) {
                return new ModifierSample(material, multiplier);
            }
        }
        return ModifierSample.NONE;
    }

    private Block locateRailBlock(Block block) {
        if (RailGeometry.railAt(block) != null) {
            return block;
        }
        Block below = block.getRelative(BlockFace.DOWN);
        return RailGeometry.railAt(below) != null ? below : null;
    }
}
