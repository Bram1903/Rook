/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.vertical;

import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.protocol.geometry.rotation.Sine;

public final class Jump {

    public static final float SWIM_UP = 0.04F; // LivingEntity.jumpInLiquid

    private static final float MIN_POWER = 1.0E-5F; // LivingEntity.jumpFromGround
    private static final double SPRINT_BOOST = 0.2; // LivingEntity.jumpFromGround
    private static final float BOOST_PER_LEVEL = 0.1F; // LivingEntity.getJumpBoostPower
    private static final int MAX_RISE_TICKS = 40;

    private final Sine sine;

    public Jump(Sine sine) {
        this.sine = sine;
    }

    public void apply(Tick tick, Branch branch) {
        if (branch.jumps()) {
            jumpFromGround(tick, branch);
        }
        if (branch.swimsUp()) {
            branch.movement().y().add(SWIM_UP, SWIM_UP);
        }
    }

    public void jumpFromGround(Tick tick, Branch branch) {
        float minPower = minPower(tick, 1.0F);
        float maxPower = maxPower(tick, 1.0F);
        if (maxPower <= MIN_POWER) {
            return;
        }
        Span y = branch.movement().y();
        y.set(Math.max(minPower, y.min()), Math.max(maxPower, y.max()));
        if (branch.sprinting()) {
            float angle = Degrees.toRadians(tick.current().yaw());
            double boostX = -sine.sin(angle) * SPRINT_BOOST;
            double boostZ = sine.cos(angle) * SPRINT_BOOST;
            branch.movement().x().add(boostX, boostX);
            branch.movement().z().add(boostZ, boostZ);
        }
    }

    public static double maxFromGround(Tick tick) {
        return maxPower(tick, 1.0F);
    }

    // LivingEntity.travelInAir
    public static double maxHeight(Tick tick) {
        double gravity = tick.attributes().gravity().min();
        double motion = maxFromGround(tick);
        double height = 0.0;
        for (int risen = 0; risen < MAX_RISE_TICKS && motion > 0.0; risen++) {
            height += motion;
            motion = (motion - gravity) * AirTravel.VERTICAL_AIR_DRAG;
        }
        return height;
    }

    public static float minPower(Tick tick, float multiplier) {
        return jumpPower(
                tick.attributes().jumpStrength().min(),
                multiplier,
                tick.collision().ground().jump().min(),
                tick.effects().jumpBoost().min());
    }

    public static float maxPower(Tick tick, float multiplier) {
        return jumpPower(
                tick.attributes().jumpStrength().max(),
                multiplier,
                tick.collision().ground().jump().max(),
                tick.effects().jumpBoost().max());
    }

    // LivingEntity.getJumpPower
    private static float jumpPower(double jumpStrength, float multiplier, double jumpFactor, double amplifier) {
        float jumpBoostPower = BOOST_PER_LEVEL * ((float) amplifier + 1.0F);
        return (float) jumpStrength * multiplier * (float) jumpFactor + jumpBoostPower;
    }
}
