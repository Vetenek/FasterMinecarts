package dev.fasterminecarts.rail;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Powerable;
import org.bukkit.block.data.Rail;

public record RailPosition(Block block, Rail rail) {

    public Rail.Shape shape() {
        return rail.getShape();
    }

    public boolean isPoweredBoostRail() {
        return block.getType() == Material.POWERED_RAIL
                && rail instanceof Powerable powerable
                && powerable.isPowered();
    }
}
