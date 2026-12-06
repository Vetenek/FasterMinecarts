package dev.fasterminecarts.rail;

import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Rail;
import org.bukkit.util.Vector;

public final class RailGeometry {

    private static final double RAIL_SURFACE_OFFSET = 0.0625;

    private static final BlockFace[] NORTH_SOUTH_AXIS = {BlockFace.NORTH, BlockFace.SOUTH};
    private static final BlockFace[] EAST_WEST_AXIS = {BlockFace.EAST, BlockFace.WEST};
    private static final BlockFace[] SOUTH_EAST_CURVE = {BlockFace.SOUTH, BlockFace.EAST};
    private static final BlockFace[] SOUTH_WEST_CURVE = {BlockFace.SOUTH, BlockFace.WEST};
    private static final BlockFace[] NORTH_WEST_CURVE = {BlockFace.NORTH, BlockFace.WEST};
    private static final BlockFace[] NORTH_EAST_CURVE = {BlockFace.NORTH, BlockFace.EAST};

    private RailGeometry() {
    }

    public static Rail railAt(Block block) {
        if (!Tag.RAILS.isTagged(block.getType())) {
            return null;
        }
        BlockData data = block.getBlockData();
        return data instanceof Rail rail ? rail : null;
    }

    public static RailPosition positionAt(Block block) {
        Rail rail = railAt(block);
        return rail == null ? null : new RailPosition(block, rail);
    }

    public static boolean isCurve(Rail.Shape shape) {
        return switch (shape) {
            case NORTH_EAST, NORTH_WEST, SOUTH_EAST, SOUTH_WEST -> true;
            default -> false;
        };
    }

    public static boolean isAscending(Rail.Shape shape) {
        return ascentFace(shape) != null;
    }

    public static BlockFace ascentFace(Rail.Shape shape) {
        return switch (shape) {
            case ASCENDING_EAST -> BlockFace.EAST;
            case ASCENDING_WEST -> BlockFace.WEST;
            case ASCENDING_NORTH -> BlockFace.NORTH;
            case ASCENDING_SOUTH -> BlockFace.SOUTH;
            default -> null;
        };
    }

    public static BlockFace[] connections(Rail.Shape shape) {
        return switch (shape) {
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> EAST_WEST_AXIS;
            case SOUTH_EAST -> SOUTH_EAST_CURVE;
            case SOUTH_WEST -> SOUTH_WEST_CURVE;
            case NORTH_WEST -> NORTH_WEST_CURVE;
            case NORTH_EAST -> NORTH_EAST_CURVE;
            default -> NORTH_SOUTH_AXIS;
        };
    }

    public static BlockFace initialExit(Rail.Shape shape, Vector velocity) {
        BlockFace[] faces = connections(shape);
        return alignment(faces[0], velocity) >= alignment(faces[1], velocity) ? faces[0] : faces[1];
    }

    public static BlockFace exitFace(Rail.Shape shape, BlockFace moving) {
        BlockFace entry = moving.getOppositeFace();
        BlockFace[] faces = connections(shape);
        if (faces[0] == entry) {
            return faces[1];
        }
        if (faces[1] == entry) {
            return faces[0];
        }
        return null;
    }

    public static RailPosition follow(Block current, Rail.Shape shape, BlockFace exit) {
        Block ahead = current.getRelative(exit);
        if (!isLoaded(ahead)) {
            return null;
        }
        if (ascentFace(shape) == exit) {
            RailPosition above = positionAt(ahead.getRelative(BlockFace.UP));
            if (above != null) {
                return above;
            }
        }
        RailPosition level = positionAt(ahead);
        if (level != null) {
            return level;
        }
        return positionAt(ahead.getRelative(BlockFace.DOWN));
    }

    public static double surfaceHeight(Block railBlock, Rail.Shape shape, double x, double z) {
        double base = railBlock.getY() + RAIL_SURFACE_OFFSET;
        BlockFace ascent = ascentFace(shape);
        if (ascent == null) {
            return base;
        }
        double localX = x - railBlock.getX();
        double localZ = z - railBlock.getZ();
        double progress = switch (ascent) {
            case EAST -> localX;
            case WEST -> 1.0 - localX;
            case SOUTH -> localZ;
            default -> 1.0 - localZ;
        };
        return base + Math.max(0.0, Math.min(1.0, progress));
    }

    public static void alignLateral(Vector velocity, Rail.Shape shape, double tolerance) {
        if (isCurve(shape)) {
            return;
        }
        if (connections(shape)[0] == BlockFace.NORTH) {
            if (Math.abs(velocity.getX()) > tolerance) {
                velocity.setX(0.0);
            }
        } else if (Math.abs(velocity.getZ()) > tolerance) {
            velocity.setZ(0.0);
        }
    }

    private static double alignment(BlockFace face, Vector velocity) {
        return face.getModX() * velocity.getX() + face.getModZ() * velocity.getZ();
    }

    private static boolean isLoaded(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4);
    }
}
