/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.simulation.travel.fluid.JumpOutOfFluid;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.velocity.knockback.ApplyKnockback;
import ac.rook.core.simulation.velocity.knockback.KnockbackBranch;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.shape.RiseQuery;
import ac.rook.core.world.collision.step.StepHeights;

public final class StepUp {

    private final BlockCollisionQuery collisionQuery;
    private final EntityColliders colliders;
    private final RiseQuery rises;
    private final StepHeights stepHeights;
    private final ApplyKnockback applyKnockback = new ApplyKnockback();
    private final KnockbackBranch knockback = new KnockbackBranch();
    private final Area velocity = new Area();

    public StepUp(BlockCollisionQuery collisionQuery, EntityColliders colliders) {
        this.collisionQuery = collisionQuery;
        this.colliders = colliders;
        this.stepHeights = collisionQuery.stepHeights(colliders::mayBlock);
        this.rises = collisionQuery.rises(colliders::mayBlock);
    }

    public void collect(Tick tick, MovedBox box, BlockCollision into) {
        if (!tick.roseFromGround() && !tick.roseLanding()) {
            return;
        }
        into.riseAfterStep(riseAfterStep(tick));
        into.secondStep(stepBefore(tick));
        collisionQuery.findStepUp(box, into);
        colliders.collectStepUp(box, into);
        if (into.steppedUp().isFalse() && mayReachEdge(tick, box, into)) {
            into.steppedUp(TriState.UNKNOWN);
        }
        if (tick.roseLanding()) {
            double fall = maxFall(tick, into);
            collisionQuery.findLanding(box, fall, into);
            colliders.collectLanding(box, fall, into);
            if (tick.mover() == Mover.STRIDER) {
                collisionQuery.findLavaLanding(box, fall, into);
            }
        }
    }

    // whatever makes a rise uncertain, such as an effect that may have ended, leaves one end of it or the other
    // Entity.collide, where a boat never steps up
    public void collectRiseStops(Tick tick, MovedBox box, double minRise, double maxRise, BlockCollision into) {
        if (tick.attributes().stepHeight().max() <= 0.0) {
            return;
        }
        rises.collect(box, tick.movedX(), tick.movedZ(), maxRise, into);
        if (minRise < maxRise) {
            rises.collect(box, tick.movedX(), tick.movedZ(), minRise, into);
        }
    }

    // with each number of knockbacks it may have applied, since the highest rise may meet a wall that another clears
    public void collectCarriedRiseStops(Tick tick, MovedBox box, BlockCollision into) {
        velocity.set(0.0, 0.0, 0.0);
        Span rise = velocity.y().set(-tick.carriedFall(), tick.carriedRise());
        long applied = Knockbacks.NONE;
        knockback.update(tick.knockbacks(), applied);
        for (int index = 0; index < knockback.count(); index++) {
            long appliedThrough = knockback.appliedThrough(index);
            applyKnockback.apply(tick, applied, appliedThrough, velocity);
            collectRiseStops(tick, box, rise.min(), rise.max(), into);
            applied = appliedThrough;
        }
    }

    private static double stepBefore(Tick tick) {
        TickVehicle vehicle = tick.vehicle();
        double stepped = vehicle.hasTwoMoves() ? tick.attributes().stepHeight().max() : 0.0;
        return vehicle.mount().ticks() == 1
                ? stepped + vehicle.mount().interpolation().y().max()
                : stepped;
    }

    private boolean mayReachEdge(Tick tick, MovedBox box, BlockCollision collision) {
        double feet = box.now().minY();
        double maxStep = tick.attributes().stepHeight().max() + collision.secondStep() + collision.riseAfterStep();
        return tick.movedY() <= maxStep + SentPosition.THRESHOLD
                && stepHeights.mayHave(feet - collision.riseAfterStep(), feet, box.bounds());
    }

    // ServerboundMoveVehiclePacket.fromEntity sends the target of an interpolation, which takes the mount's own motion
    // a tick late, so one move of a mounting tick may hold a step up and the jump or the swim behind it
    private static double riseAfterStep(Tick tick) {
        TickVehicle vehicle = tick.vehicle();
        if (vehicle.mount().ticks() <= 1) {
            return 0.0;
        }
        BlockCollision collision = tick.collision();
        TriState inFluid = collision.water().touches().or(collision.lava().touches());
        double swim = tick.mover().ridden() && inFluid.canBeTrue() ? JumpOutOfFluid.JUMP_OUT : 0.0;
        TriState jumps = vehicle.ridden().jumps();
        double jump = jumps.canBeTrue() ? Jump.maxPower(tick, vehicle.ridden().jumpScale()) : 0.0;
        return Math.max(swim, jump);
    }

    // PistonMovingBlockEntity.moveCollidedEntities may move it off the floor it landed on in the same tick
    public void collectLandingBeforePush(Tick tick, MovedBox box, BlockCollision into) {
        if (into.pushed().isZero() || tick.current().onGround()) {
            into.landedBeforePush(TriState.FALSE);
            return;
        }
        double reach = Math.max(into.pushed().y().max(), 0.0) + MovedBox.COLLIDER_GAP;
        boolean onEntity = colliders.mayCarry(box.bounds());
        into.landedBeforePush(onEntity ? TriState.UNKNOWN : collisionQuery.groundWithin(box.bounds(), reach));
    }

    // Entity.collide steps up in the move of a push as well, from the ground and beside the player's own step
    public void collectStepWithPush(Tick tick, MovedBox box, BlockCollision into) {
        double steps = 2.0 * tick.attributes().stepHeight().max();
        double lift = Math.max(into.pushed().y().max(), 0.0);
        boolean mayStep = tick.mayPushOff() || into.landedBeforePush().canBeTrue();
        if (mayStep
                && into.pushed().mayBeSideways()
                && tick.movedY() > SentPosition.THRESHOLD
                && tick.movedY() <= steps + lift + SentPosition.THRESHOLD
                && mayStandWithin(box.now(), lift + MovedBox.COLLIDER_GAP)) {
            into.pushed().y().add(0.0, steps);
            into.steppedUp(into.steppedUp().or(TriState.UNKNOWN));
        }
    }

    // on the moving piston itself as well, whose place is never certain
    private boolean mayStandWithin(MutableBox feet, double reach) {
        return colliders.mayCarry(feet)
                || collisionQuery.groundWithin(feet, reach).canBeTrue();
    }

    // Entity.collide: a step up that ends above the start of the tick is higher than the fall before it
    private static double maxFall(Tick tick, BlockCollision collision) {
        boolean onlyStepped = collision.pushed().isZero() && collision.putBack().isZero();
        double stepHeight = tick.attributes().stepHeight().max();
        return onlyStepped ? Math.min(tick.maxFall(), stepHeight) : tick.maxFall();
    }
}
