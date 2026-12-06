package dev.fasterminecarts.cart;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.CommandMinecart;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.entity.minecart.HopperMinecart;
import org.bukkit.entity.minecart.PoweredMinecart;
import org.bukkit.entity.minecart.SpawnerMinecart;
import org.bukkit.entity.minecart.StorageMinecart;

public enum MinecartCategory {

    EMPTY("empty"),
    PLAYER("player"),
    MOB("mob"),
    CHEST("chest"),
    HOPPER("hopper"),
    FURNACE("furnace"),
    TNT("tnt"),
    SPAWNER("spawner"),
    COMMAND("command");

    private final String configKey;

    MinecartCategory(String configKey) {
        this.configKey = configKey;
    }

    public String configKey() {
        return configKey;
    }

    public static MinecartCategory of(Minecart cart) {
        if (cart instanceof HopperMinecart) {
            return HOPPER;
        }
        if (cart instanceof StorageMinecart) {
            return CHEST;
        }
        if (cart instanceof PoweredMinecart) {
            return FURNACE;
        }
        if (cart instanceof ExplosiveMinecart) {
            return TNT;
        }
        if (cart instanceof SpawnerMinecart) {
            return SPAWNER;
        }
        if (cart instanceof CommandMinecart) {
            return COMMAND;
        }
        if (cart.isEmpty()) {
            return EMPTY;
        }
        for (Entity passenger : cart.getPassengers()) {
            if (passenger instanceof Player) {
                return PLAYER;
            }
        }
        return MOB;
    }
}
