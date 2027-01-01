/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.tick.modifier.MovementAttributes;
import ac.rook.core.simulation.tick.modifier.MovementEffects;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.protocol.geometry.vector.Vector3d;

// LivingEntity.travel of a player that holds no key
final class KnockbackMotion {

    private static final double MIN_MOTION = 0.003; // LivingEntity.aiStep
    private static final double SLOW_FALLING = 0.01; // LivingEntity.getEffectiveGravity
    private static final double LEVITATION_PER_LEVEL = 0.05; // LivingEntity.travelInAir
    private static final double LEVITATION_PULL = 0.2; // LivingEntity.travelInAir
    private static final double MAX_CLIMB = 0.15F; // LivingEntity.handleOnClimbable
    private static final double CLIMB_UP = 0.2; // LivingEntity.handleRelativeFrictionAndCalculateMovement
    private static final double WATER_DRAG = 0.8F; // LivingEntity.travelInWater
    private static final double LAVA_DRAG = 0.5; // LivingEntity.travelInLava
    private static final double SHALLOW_LAVA = 0.4; // Entity.getFluidJumpThreshold
    private static final double WATER_GRAVITY = 1.0 / 16.0; // LivingEntity.getFluidFallingAdjustedMovement
    private static final double LAVA_GRAVITY = 1.0 / 4.0; // LivingEntity.travelInLava
    private static final double RESTING = 0.005; // LivingEntity.getFluidFallingAdjustedMovement
    private static final double WEB_SIDEWAYS = 0.25; // WebBlock.entityInside
    private static final double WEB_VERTICAL = 0.05F; // WebBlock.entityInside
    private static final double SLIME_SPEED = 0.4; // SlimeBlock.stepOn
    private static final double SLIME_SPEED_BY_BOUNCE = 0.2; // SlimeBlock.stepOn
    private static final double SLIME_STEP = 0.1; // SlimeBlock.stepOn

    private final MovementAttributes attributes;
    private final MovementEffects effects;
    private double x;
    private double y;
    private double z;
    private boolean falls;
    private boolean held;

    KnockbackMotion(MovementAttributes attributes, MovementEffects effects) {
        this.attributes = attributes;
        this.effects = effects;
    }

    void set(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    Vector3d asVector() {
        return Vector3d.of(x, y, z);
    }

    boolean floats() {
        return effects.levitation().max() >= 0.0 || effects.slowFalling().canBeTrue();
    }

    void push(PendingKnockback knockback) {
        if (knockback.replaces()) {
            set(0.0, 0.0, 0.0);
        }
        Area motion = knockback.motion();
        x += motion.x().middle();
        y += motion.y().middle();
        z += motion.z().middle();
    }

    boolean rises() {
        return y > 0.0;
    }

    // whether the fall counts, which water, a ladder and a cobweb end
    boolean falls() {
        return falls;
    }

    boolean stopped(SimulatedPlayer player) {
        return Math.hypot(x, z) < MIN_MOTION && (player.onGround() || held);
    }

    void tick(SimulatedPlayer player) {
        ServerSurroundings around = player.surroundings();
        around.findFluids(player.box());
        boolean inWater = around.waterHeight() > 0.0;
        boolean inLava = !inWater && around.lavaHeight() > 0.0;
        boolean climbs =
                around.climbable(player.at().x(), player.at().y(), player.at().z());
        boolean inWeb = around.inCobweb(player.box());
        held = inWater || inLava || climbs || inWeb;
        falls = !held
                && effects.slowFalling().canBeFalse()
                && effects.levitation().max() < 0.0;
        startMoving();
        boolean falling = y <= 0.0;
        double friction = player.onGround() ? around.friction(player.at().y()) : 1.0;
        if (climbs && !inWater && !inLava) {
            climb();
        }
        move(player, inWeb);
        if (player.hitWall()
                && around.climbable(
                        player.at().x(), player.at().y(), player.at().z())) {
            y = CLIMB_UP;
        }
        if (inWater) {
            drag(WATER_DRAG, WATER_DRAG);
            sink(falling);
        } else if (inLava) {
            travelInLava(around.lavaHeight(), falling);
        } else {
            travelInAir((float) friction);
        }
    }

    private void startMoving() {
        if (Math.hypot(x, z) < MIN_MOTION) {
            x = 0.0;
            z = 0.0;
        }
        if (Math.abs(y) < MIN_MOTION) {
            y = 0.0;
        }
    }

    private void climb() {
        x = Math.clamp(x, -MAX_CLIMB, MAX_CLIMB);
        y = Math.max(y, -MAX_CLIMB);
        z = Math.clamp(z, -MAX_CLIMB, MAX_CLIMB);
    }

    // Entity.move
    private void move(SimulatedPlayer player, boolean inWeb) {
        if (inWeb) {
            player.move(x * WEB_SIDEWAYS, y * WEB_VERTICAL, z * WEB_SIDEWAYS);
            set(0.0, 0.0, 0.0);
        } else {
            player.move(x, y, z);
        }
        x = player.stoppedX() ? 0.0 : x;
        z = player.stoppedZ() ? 0.0 : z;
        ServerSurroundings around = player.surroundings();
        double feet = player.at().y();
        if (player.stoppedY()) {
            y = y < 0.0 ? -y * around.bounce(feet) : 0.0;
        }
        if (player.onGround() && Math.abs(y) < SLIME_STEP && around.onSlime(feet)) {
            drag(SLIME_SPEED + Math.abs(y) * SLIME_SPEED_BY_BOUNCE, 1.0);
        }
        float speed = around.speedFactor(player.at().x(), feet, player.at().z());
        double efficiency = attributes.movementEfficiency().min();
        drag(speed + efficiency * (1.0F - speed), 1.0);
    }

    private void drag(double sideways, double vertical) {
        x *= sideways;
        y *= vertical;
        z *= sideways;
    }

    private void travelInAir(float friction) {
        if (effects.levitation().max() >= 0.0) {
            y += (LEVITATION_PER_LEVEL * (effects.levitation().max() + 1.0) - y) * LEVITATION_PULL;
        } else {
            y -= gravity(y <= 0.0);
        }
        float blockFriction = AirTravel.modified(friction, attributes.frictionModifier(), true);
        float airDrag = AirTravel.modified(AirTravel.AIR_DRAG, attributes.airDragModifier(), true);
        drag(
                blockFriction * airDrag,
                AirTravel.modified(AirTravel.VERTICAL_AIR_DRAG, attributes.airDragModifier(), true));
    }

    private void travelInLava(double height, boolean falling) {
        if (height <= SHALLOW_LAVA) {
            drag(LAVA_DRAG, WATER_DRAG);
            sink(falling);
        } else {
            drag(LAVA_DRAG, LAVA_DRAG);
        }
        y -= gravity(falling) * LAVA_GRAVITY;
    }

    // LivingEntity.getFluidFallingAdjustedMovement
    private void sink(boolean falling) {
        double pull = gravity(falling) * WATER_GRAVITY;
        boolean hovers = falling && Math.abs(y - RESTING) >= MIN_MOTION && Math.abs(y - pull) < MIN_MOTION;
        y = hovers ? -MIN_MOTION : y - pull;
    }

    private double gravity(boolean falling) {
        double gravity = attributes.gravity().max();
        return falling && effects.slowFalling().isTrue() ? Math.min(gravity, SLOW_FALLING) : gravity;
    }
}
