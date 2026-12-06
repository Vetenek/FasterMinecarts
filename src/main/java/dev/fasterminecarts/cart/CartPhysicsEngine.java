package dev.fasterminecarts.cart;

import dev.fasterminecarts.config.ConfigManager;
import dev.fasterminecarts.config.PluginSettings;
import dev.fasterminecarts.config.PluginSettings.EffectSettings;
import dev.fasterminecarts.config.PluginSettings.TrailDefinition;
import dev.fasterminecarts.effect.EffectService;
import dev.fasterminecarts.rail.RailGeometry;
import dev.fasterminecarts.rail.RailLookahead;
import dev.fasterminecarts.rail.RailPosition;
import dev.fasterminecarts.rail.SpeedLimits;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Rail;
import org.bukkit.entity.Minecart;
import org.bukkit.util.Vector;

public final class CartPhysicsEngine {

    private static final double VANILLA_MAX_SPEED_PER_TICK = 0.4;
    private static final double VANILLA_FLYING_MULTIPLIER = 0.95;
    private static final double VANILLA_DERAILED_MULTIPLIER = 0.5;
    private static final double VANILLA_VELOCITY_LIMIT = 2.0;
    private static final double PASSENGER_DISPLACEMENT_FACTOR = 0.75;
    private static final double GRAVITY = 0.04;
    private static final double VELOCITY_EPSILON = 1.0E-4;
    private static final double LATERAL_TOLERANCE = 0.005;
    private static final double BRAKE_EPSILON = 1.0E-3;
    private static final double MAX_SPEED_EPSILON = 1.0E-6;
    private static final int BRAKE_EFFECT_COOLDOWN_TICKS = 10;

    private final ConfigManager configManager;
    private final BlockModifierService blockModifierService;
    private final RailLookahead railLookahead;
    private final EffectService effectService;

    public CartPhysicsEngine(
            ConfigManager configManager,
            BlockModifierService blockModifierService,
            RailLookahead railLookahead,
            EffectService effectService) {
        this.configManager = configManager;
        this.blockModifierService = blockModifierService;
        this.railLookahead = railLookahead;
        this.effectService = effectService;
    }

    public void process(CartTracker tracker) {
        PluginSettings settings = configManager.settings();
        Minecart cart = tracker.cart();
        if (!isManaged(cart, settings)) {
            restoreVanilla(tracker);
            return;
        }

        double baseCap = settings.speed().limitFor(MinecartCategory.of(cart));
        double absoluteMax = settings.speed().absoluteMaxPerTick();
        Location location = cart.getLocation();
        ModifierSample sample = settings.blockModifiers().enabled()
                ? blockModifierService.sample(tracker.lastLocation(), location, settings.blockModifiers())
                : ModifierSample.NONE;

        double multiplier = sample.multiplier();
        double engineCap = Math.min(baseCap * Math.max(1.0, multiplier), absoluteMax);
        double allowed = multiplier >= 1.0 ? engineCap : baseCap * multiplier;

        double carry = cart.isEmpty() ? 1.0 : PASSENGER_DISPLACEMENT_FACTOR;
        Vector velocity = cart.getVelocity();
        Vector target = velocity.clone();
        double horizontal = Math.hypot(velocity.getX(), velocity.getZ());
        double travel = horizontal * carry;
        double newTravel = travel;
        boolean rescued = false;

        RailPosition railPosition = locateRail(location);
        if (railPosition != null) {
            tracker.resetAirborneTicks();
        } else {
            tracker.incrementAirborneTicks();
        }

        if (travel >= settings.speed().movingThresholdPerTick()) {
            if (railPosition != null) {
                allowed = Math.min(allowed, trackLimit(railPosition, velocity, travel, settings));
                newTravel = adjustSpeed(travel, allowed, sample, railPosition, settings);
                double newHorizontal = Math.min(newTravel / carry, VANILLA_VELOCITY_LIMIT);
                newTravel = newHorizontal * carry;
                scaleHorizontal(target, horizontal, newHorizontal);
                shapeVelocity(target, railPosition.shape(), newTravel, settings);
            } else if (canRescue(tracker, settings)) {
                RailPosition nearby = findNearbyRail(location, settings.physics().railHuggingSearchDepth());
                if (nearby != null) {
                    rescued = true;
                    steerOntoRail(target, nearby, location, cart, settings);
                }
            }
        }

        synchroniseCart(tracker, cart, settings, rescued);
        applyMaxSpeed(cart, Math.min(Math.max(engineCap, newTravel), absoluteMax));
        if (differs(velocity, target)) {
            cart.setVelocity(target);
        }

        playEffects(tracker, location, sample, travel, newTravel, settings);
        tracker.recordLocation(location);
    }

    public void restoreVanilla(CartTracker tracker) {
        if (!tracker.isCustomized()) {
            return;
        }
        Minecart cart = tracker.cart();
        cart.setMaxSpeed(VANILLA_MAX_SPEED_PER_TICK);
        cart.setSlowWhenEmpty(true);
        cart.setFlyingVelocityMod(uniform(VANILLA_FLYING_MULTIPLIER));
        cart.setDerailedVelocityMod(uniform(VANILLA_DERAILED_MULTIPLIER));
        tracker.markVanilla();
    }

    private boolean isManaged(Minecart cart, PluginSettings settings) {
        if (!settings.general().allowsWorld(cart.getWorld())) {
            return false;
        }
        return !settings.general().passengerOnly() || !cart.isEmpty();
    }

    private double trackLimit(RailPosition rail, Vector velocity, double travel, PluginSettings settings) {
        Rail.Shape shape = rail.shape();
        double limit = SpeedLimits.featureCap(shape, settings);
        if (settings.lookahead().enabled() && travel > SpeedLimits.lowestFeatureCap(settings)) {
            BlockFace exit = RailGeometry.initialExit(shape, velocity);
            limit = Math.min(limit, railLookahead.allowedSpeed(rail.block(), shape, exit, settings));
        }
        return limit;
    }

    private double adjustSpeed(
            double travel,
            double allowed,
            ModifierSample sample,
            RailPosition rail,
            PluginSettings settings) {
        if (travel > allowed) {
            return Math.max(allowed, travel - settings.braking().decelerationPerTick());
        }
        double acceleration = 0.0;
        if (sample.material() != null && sample.multiplier() > 1.0) {
            acceleration += settings.blockModifiers().accelerationPerTick();
        }
        if (rail.isPoweredBoostRail()) {
            acceleration += settings.speed().poweredRailAccelerationPerTick();
        }
        return acceleration > 0.0 ? Math.min(allowed, travel + acceleration) : travel;
    }

    private void scaleHorizontal(Vector target, double horizontal, double newHorizontal) {
        if (horizontal <= 0.0 || Math.abs(newHorizontal - horizontal) < 1.0E-9) {
            return;
        }
        double factor = newHorizontal / horizontal;
        target.setX(target.getX() * factor);
        target.setZ(target.getZ() * factor);
    }

    private void shapeVelocity(Vector target, Rail.Shape shape, double travel, PluginSettings settings) {
        if (settings.physics().alignVelocityToRail()) {
            RailGeometry.alignLateral(target, shape, LATERAL_TOLERANCE);
        }
        BlockFace ascent = RailGeometry.ascentFace(shape);
        double attraction = settings.physics().downhillAttraction();
        if (ascent == null || attraction <= 0.0) {
            return;
        }
        double alongAscent = target.getX() * ascent.getModX() + target.getZ() * ascent.getModZ();
        if (alongAscent >= 0.0) {
            return;
        }
        double desired = -Math.min(attraction * travel, settings.physics().downhillMaxDownwardVelocity());
        if (target.getY() > desired) {
            target.setY(desired);
        }
    }

    private boolean canRescue(CartTracker tracker, PluginSettings settings) {
        return settings.physics().railHugging()
                && tracker.airborneTicks() <= settings.physics().railHuggingMaxAirborneTicks();
    }

    private void steerOntoRail(
            Vector target,
            RailPosition rail,
            Location location,
            Minecart cart,
            PluginSettings settings) {
        double surface = RailGeometry.surfaceHeight(rail.block(), rail.shape(), location.getX(), location.getZ());
        double maxSnap = settings.physics().railHuggingMaxSnapPerTick();
        double correction = Math.max(-maxSnap, Math.min(maxSnap, surface - location.getY()));
        target.setY(correction + (cart.hasGravity() ? GRAVITY : 0.0));
        if (settings.physics().alignVelocityToRail()) {
            RailGeometry.alignLateral(target, rail.shape(), LATERAL_TOLERANCE);
        }
    }

    private RailPosition locateRail(Location location) {
        Block block = location.getBlock();
        RailPosition here = RailGeometry.positionAt(block);
        if (here != null) {
            return here;
        }
        return RailGeometry.positionAt(block.getRelative(BlockFace.DOWN));
    }

    private RailPosition findNearbyRail(Location location, int searchDepth) {
        Block origin = location.getBlock();
        RailPosition above = RailGeometry.positionAt(origin.getRelative(BlockFace.UP));
        if (above != null) {
            return above;
        }
        for (int offset = 2; offset <= searchDepth + 1; offset++) {
            RailPosition below = RailGeometry.positionAt(origin.getRelative(0, -offset, 0));
            if (below != null) {
                return below;
            }
        }
        return null;
    }

    private void synchroniseCart(CartTracker tracker, Minecart cart, PluginSettings settings, boolean rescued) {
        int version = configManager.version();
        if (!tracker.needsSync(version, rescued)) {
            return;
        }
        double flying = rescued ? 1.0 : settings.physics().flyingVelocityMultiplier();
        double derailed = rescued ? 1.0 : settings.physics().derailedVelocityMultiplier();
        cart.setFlyingVelocityMod(uniform(flying));
        cart.setDerailedVelocityMod(uniform(derailed));
        cart.setSlowWhenEmpty(settings.general().slowWhenEmpty());
        tracker.markSynced(version, rescued);
    }

    private void applyMaxSpeed(Minecart cart, double value) {
        if (Math.abs(cart.getMaxSpeed() - value) > MAX_SPEED_EPSILON) {
            cart.setMaxSpeed(value);
        }
    }

    private void playEffects(
            CartTracker tracker,
            Location location,
            ModifierSample sample,
            double travel,
            double newTravel,
            PluginSettings settings) {
        EffectSettings effects = settings.effects();
        tracker.tickBrakeCooldown();

        Material material = sample.material();
        if (material != tracker.lastModifierMaterial()) {
            if (material != null && sample.multiplier() > 1.0) {
                effectService.play(location, effects.boost());
            } else if (material != null && sample.multiplier() < 1.0) {
                effectService.play(location, effects.brake());
                tracker.startBrakeCooldown(BRAKE_EFFECT_COOLDOWN_TICKS);
            }
            tracker.setLastModifierMaterial(material);
        }

        if (newTravel < travel - BRAKE_EPSILON && tracker.brakeCooldown() <= 0) {
            effectService.play(location, effects.brake());
            tracker.startBrakeCooldown(BRAKE_EFFECT_COOLDOWN_TICKS);
        }

        TrailDefinition trail = effects.trail();
        if (trail.enabled() && newTravel >= trail.minSpeedPerTick() && tracker.advanceTrail(trail.intervalTicks())) {
            effectService.trail(location, trail);
        }
    }

    private boolean differs(Vector original, Vector changed) {
        return Math.abs(original.getX() - changed.getX()) > VELOCITY_EPSILON
                || Math.abs(original.getY() - changed.getY()) > VELOCITY_EPSILON
                || Math.abs(original.getZ() - changed.getZ()) > VELOCITY_EPSILON;
    }

    private Vector uniform(double value) {
        return new Vector(value, value, value);
    }
}
