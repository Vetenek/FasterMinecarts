package dev.fasterminecarts.cart;

import org.bukkit.Material;

public record ModifierSample(Material material, double multiplier) {

    public static final ModifierSample NONE = new ModifierSample(null, 1.0);

    public double deviation() {
        return Math.abs(multiplier - 1.0);
    }
}
