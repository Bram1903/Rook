/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Direction;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public final class MoveResult {

    @Getter(AccessLevel.NONE)
    private final Area sentMotion = new Area();

    private Area motion = sentMotion;
    private Span movementY = sentMotion.y();
    private Span yBeforeTravel = sentMotion.y();
    private TriState inWater = TriState.UNKNOWN;
    private TriState inLava = TriState.UNKNOWN;
    private TriState fallFlying = TriState.UNKNOWN;
    private TriState flying = TriState.UNKNOWN;
    private TriState sprinting = TriState.UNKNOWN;
    private TriState falling = TriState.UNKNOWN;
    private TriState jumping = TriState.UNKNOWN;
    private TriState shifting = TriState.UNKNOWN;
    private TriState slippery = TriState.UNKNOWN;
    private TriState horizontalCollision = TriState.UNKNOWN;
    private boolean onGround;
    private boolean mayLeaveFluid;
    private boolean mayHitCeiling;
    private boolean spins;

    @Getter(AccessLevel.NONE)
    private boolean mayFallAsSent;

    public MoveResult of(Tick tick, Branch branch) {
        boolean vehicle = tick.mover().vehicle();
        boolean jumps = !vehicle && branch.keys().jump();
        motion = branch.afterMove();
        movementY = branch.movement().y();
        yBeforeTravel = branch.fallFlying() ? branch.yBeforeGlide() : movementY;
        inWater = TriState.of(branch.inWater());
        inLava = TriState.of(branch.inLava() && !branch.inWater());
        fallFlying = TriState.of(branch.fallFlying());
        flying = TriState.of(branch.flying());
        sprinting = TriState.of(branch.sprinting());
        falling = falling(movementY);
        jumping = TriState.of(jumps);
        shifting = TriState.of(!vehicle && branch.keys().shift());
        slippery = TriState.of(branch.slippery());
        horizontalCollision = vehicle ? branch.stoppedSideways() : TriState.of(tick.horizontalCollision());
        onGround = branch.onGround();
        mayLeaveFluid = jumps || branch.swimming() || tick.mover().ridden();
        mayHitCeiling = false;
        spins = spins(tick, branch);
        mayFallAsSent = false;
        return this;
    }

    public MoveResult fromSent(Tick tick, boolean possible) {
        boolean vehicle = tick.mover().vehicle();
        motion = sentMotion;
        movementY = sentMotion.y();
        yBeforeTravel = movementY;
        flying = tick.flight().flying();
        fallFlying = tick.flight().fallFlying();
        inWater = tick.travelsInWater().and(flying.not());
        inLava = tick.travelsInLava().and(flying.not()).and(inWater.not());
        sprinting = vehicle ? TriState.FALSE : tick.sprint().sprinting();
        falling = TriState.UNKNOWN;
        jumping = tick.keys().mayHoldJump() ? TriState.UNKNOWN : TriState.FALSE;
        shifting = vehicle ? TriState.FALSE : tick.keys().shift();
        slippery = tick.collision().ground().slippery();
        horizontalCollision = horizontalCollision(tick, vehicle);
        onGround = tick.previous().onGround();
        mayLeaveFluid = true;
        mayHitCeiling = tick.current().onGround()
                || tick.collision().collides(Direction.UP).canBeTrue();
        spins = tick.spin().spinning();
        mayFallAsSent = possible;
        return this;
    }

    public MoveResult inAir() {
        onGround = false;
        return this;
    }

    public static boolean spins(Tick tick, Branch branch) {
        return tick.spin().spinning() && (branch.spins() || branch.launches());
    }

    public boolean mayFallFully(Tick tick) {
        return mayFallAsSent || movementY.distanceTo(tick.movedY()) <= Offsets.TOLERANCE;
    }

    public Area sentMotion() {
        return sentMotion;
    }

    private static TriState horizontalCollision(Tick tick, boolean vehicle) {
        if (!vehicle) {
            return TriState.of(tick.horizontalCollision());
        }
        return tick.collision().mayHitWall() ? TriState.UNKNOWN : TriState.FALSE;
    }

    private static TriState falling(Span y) {
        if (y.max() <= 0.0) {
            return TriState.TRUE;
        }
        return y.min() <= 0.0 ? TriState.UNKNOWN : TriState.FALSE;
    }
}
