package dev.fasterminecarts.cart;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Minecart;

public final class CartTracker {

    private final Minecart cart;
    private Location lastLocation;
    private Material lastModifierMaterial;
    private int appliedVersion = -1;
    private boolean appliedRescue;
    private int airborneTicks;
    private int brakeCooldown;
    private int trailCounter;
    private boolean customized;

    public CartTracker(Minecart cart) {
        this.cart = cart;
    }

    public Minecart cart() {
        return cart;
    }

    public Location lastLocation() {
        return lastLocation;
    }

    public void recordLocation(Location location) {
        this.lastLocation = location;
    }

    public Material lastModifierMaterial() {
        return lastModifierMaterial;
    }

    public void setLastModifierMaterial(Material material) {
        this.lastModifierMaterial = material;
    }

    public boolean needsSync(int version, boolean rescue) {
        return appliedVersion != version || appliedRescue != rescue;
    }

    public void markSynced(int version, boolean rescue) {
        this.appliedVersion = version;
        this.appliedRescue = rescue;
        this.customized = true;
    }

    public boolean isCustomized() {
        return customized;
    }

    public void markVanilla() {
        this.customized = false;
        this.appliedVersion = -1;
        this.appliedRescue = false;
    }

    public int airborneTicks() {
        return airborneTicks;
    }

    public void resetAirborneTicks() {
        this.airborneTicks = 0;
    }

    public void incrementAirborneTicks() {
        this.airborneTicks++;
    }

    public int brakeCooldown() {
        return brakeCooldown;
    }

    public void startBrakeCooldown(int ticks) {
        this.brakeCooldown = ticks;
    }

    public void tickBrakeCooldown() {
        if (brakeCooldown > 0) {
            brakeCooldown--;
        }
    }

    public boolean advanceTrail(int interval) {
        trailCounter++;
        if (trailCounter >= Math.max(1, interval)) {
            trailCounter = 0;
            return true;
        }
        return false;
    }
}
