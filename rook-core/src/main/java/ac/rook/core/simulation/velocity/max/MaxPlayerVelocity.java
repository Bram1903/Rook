/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.max;

import ac.rook.core.entity.position.state.Sleeping;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.input.horizontal.Sprint;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.input.vertical.RiptideLaunch;
import ac.rook.core.simulation.push.fluid.PlayerCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.AcceptedTeleport;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.world.collision.BlockCollision;

public final class MaxPlayerVelocity extends MaxVelocity {

    private static final double GROUND_STEPS = 1.0 / (1.0 - 0.6F * 0.91F); // LivingEntity.travelInAir, on the ground
    private static final double FLIGHT_STEPS = 1.0 / (1.0 - 0.91F); // LivingEntity.travelInAir, in the air
    private static final double FLIGHT_SPRINT = 2.0; // Player.getFlyingSpeed
    private static final double FLIGHT_KEYS = 3.0; // LocalPlayer.aiStep
    private static final double FLIGHT_RISE = FLIGHT_KEYS / (1.0 - 0.6); // Player.travel
    private static final double SPRINT_JUMP = 0.2; // LivingEntity.jumpFromGround
    private static final double SWIM_UP = 0.04F; // LivingEntity.jumpInLiquid
    private static final double GLIDE_FALL = 0.1; // LivingEntity.updateFallFlyingMovement, a fall turned forward
    private static final double GLIDE_CLIMB = 0.04 * 3.2; // LivingEntity.updateFallFlyingMovement, speed turned up
    private static final double ROCKET_SPEED = 1.7; // FireworkRocketEntity.tick, where its pull and drag are even
    private static final double BED_BOUNCE = 0.75F; // Blocks, 0.66 before 26.2
    private static final Area AT_REST = new Area().set(0.0, 0.0, 0.0);

    @Override
    protected void collect(Tick tick, PossibleVelocities before, long appliedThrough, PossibleVelocities into) {
        nextMotion.clear();
        if (before.isEmpty()) {
            include(tick, AT_REST, Knockbacks.NONE, appliedThrough);
        }
        for (int index = 0; index < before.count(); index++) {
            if (!tick.knockbacks().anyUnknown(appliedThrough + 1, before.applied(index))) {
                include(tick, before.area(index), before.applied(index), appliedThrough);
            }
        }
        if (!nextMotion.x().isEmpty()) {
            addKeys(tick);
            push(nextMotion.x(), tick.entityPush().x());
            push(nextMotion.z(), tick.entityPush().z());
            into.add(nextMotion, appliedThrough, tick.spin().spinning());
        }
    }

    // LivingEntity.travel moves by what the keys add, and its drag takes as much away again
    private void addKeys(Tick tick) {
        double flyingSpeed =
                tick.flight().flying().canBeTrue() ? tick.flight().flyingSpeed().max() : 0.0;
        double sideways =
                Math.max(Sprint.speed(tick.attributes().movementSpeed().max(), true), flyingSpeed * FLIGHT_SPRINT)
                        + PlayerCurrent.WATER_FLOW_SCALE
                        + (tick.previous().onGround() ? SPRINT_JUMP : 0.0);
        motion.set(nextMotion);
        motion.x().add(-sideways, sideways);
        motion.y().add(-flyingSpeed * FLIGHT_KEYS, Math.max(SWIM_UP, flyingSpeed * FLIGHT_KEYS));
        motion.z().add(-sideways, sideways);
        if (tick.spin().mayHop()) {
            motion.y().add(0.0, RiptideLaunch.HOP);
        }
    }

    private static void push(Span axis, Span push) {
        double drag = maxAbs(axis) * (1.0 - AirTravel.AIR_DRAG);
        axis.add(Math.min(0.0, push.min() + drag), Math.max(0.0, push.max() - drag));
    }

    private void include(Tick tick, Area before, long applied, long appliedThrough) {
        walk(tick, before);
        if (tick.flight().flying().canBeTrue()) {
            fly(tick.flight().flyingSpeed().max());
        }
        if (tick.flight().fallFlying().canBeTrue()) {
            glide(before, tick.flight().maxRockets() > 0 ? ROCKET_SPEED : 0.0);
        }
        if (tick.teleports().teleported()) {
            teleport(tick.teleports().accepted());
        }
        push(
                tick.knockbacks(),
                applied,
                appliedThrough,
                tick.attributes().gravity().max());
        if (tick.spin().launch().canBeTrue()) {
            add(tick.spin().strength().max());
        }
        includeNext();
    }

    private void walk(Tick tick, Area before) {
        double gravity = tick.attributes().gravity().max();
        double walked = tick.attributes().movementSpeed().max() * GROUND_STEPS + SPRINT_JUMP;
        sideways = Math.max(maxSideways(before), walked);
        upward = Math.max(before.y().max(), mayRise(tick) ? Jump.maxFromGround(tick) : 0.0);
        downward = Math.max(gravity - before.y().min(), gravity);
        if (tick.pose().sleepUpdated()) {
            double fall = fallOntoBed(tick, gravity);
            upward = Math.max(upward, Math.min(downward, fall) * BED_BOUNCE);
            downward = Math.max(downward, Math.min(fall, gravity - tick.movedY())); // it may have begun unseen
        }
    }

    private static boolean mayRise(Tick tick) {
        BlockCollision collision = tick.collision();
        return !tick.movedUnseen()
                || tick.previous().onGround()
                || tick.current().onGround()
                || collision.water().touches().canBeTrue()
                || collision.lava().touches().canBeTrue()
                || collision.climbable().before().canBeTrue()
                || collision.climbable().after().canBeTrue()
                || tick.effects().levitation().max() >= 0.0;
    }

    private static double fallOntoBed(Tick tick, double gravity) {
        double speed = tick.pose().speedToBed();
        double height = Sleeping.STAND_UP_HEIGHT + tick.carriedRise();
        return Math.sqrt(speed * speed + 2.0 * gravity * height) + gravity;
    }

    private void fly(double flyingSpeed) {
        sideways = Math.max(sideways, flyingSpeed * FLIGHT_SPRINT * FLIGHT_STEPS);
        upward = Math.max(upward, flyingSpeed * FLIGHT_RISE);
        downward = Math.max(downward, flyingSpeed * FLIGHT_RISE);
    }

    private void glide(Area before, double rocketSpeed) {
        double length = Math.max(sideways, Math.hypot(maxAbs(before.x()), maxAbs(before.z())));
        sideways = Math.max(length + downward * GLIDE_FALL, rocketSpeed);
        upward = Math.max(upward + sideways * GLIDE_CLIMB, rocketSpeed);
        downward = Math.max(downward, rocketSpeed);
    }

    private void teleport(AcceptedTeleport accepted) {
        if (accepted.rotatesMotion()) {
            sideways += Math.max(upward, downward);
            upward = sideways;
            downward = sideways;
        }
        add(accepted.maxMotion());
    }

    private void add(double speed) {
        sideways += speed;
        upward += speed;
        downward += speed;
    }
}
