/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.player;

import ac.rook.core.entity.Entities;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.collision.StepUp;
import ac.rook.core.simulation.environment.player.pose.PlayerPose;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.input.vertical.RiptideLaunch;
import ac.rook.core.simulation.result.UncheckedReason;
import ac.rook.core.simulation.result.UncheckedTicks;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.travel.fluid.JumpOutOfFluid;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.inside.InsideBlocks;
import ac.rook.core.world.collision.support.SupportedMove;

public final class PlayerSurroundings {

    private final BlockCollisionQuery collisionQuery;
    private final EntityColliders colliders;
    private final StepUp stepUp;
    private final PoseCollision poseCollision;
    private final EntityContacts entityContacts;
    private final PlayerSize size;
    private final PlayerPose pose;
    private final LoadingPush loadingPush;
    private final MovedBox box = new MovedBox();
    private final SupportedMove move = new SupportedMove();
    private final MutableBox posed = MutableBox.empty();
    private final MutableBox path = MutableBox.empty();
    private final InsideBlocks insideBeforeSpectating = new InsideBlocks();
    private final UncheckedTicks uncheckedTicks = new UncheckedTicks();
    private boolean lastSent = true;

    public PlayerSurroundings(
            BlockCollisionQuery collisionQuery,
            Entities entities,
            Vehicle vehicle,
            EntityColliders colliders,
            PlayerSize size,
            PlayerPose pose) {
        this.collisionQuery = collisionQuery;
        this.colliders = colliders;
        this.stepUp = new StepUp(collisionQuery, colliders);
        this.poseCollision = new PoseCollision(collisionQuery, colliders, size, pose);
        this.entityContacts = new EntityContacts(entities, vehicle, size);
        this.size = size;
        this.pose = pose;
        this.loadingPush = new LoadingPush(collisionQuery, entities);
    }

    public void applyTo(Tick tick) {
        if (tick.spawn().firstTick()) {
            newPlayer(tick);
        }
        if (tick.spawn().newPlayer()) {
            applyLoading(tick);
        } else if (meetsNoBlock(tick)) {
            applyUntouched(tick, tick.collision());
            move.support().within(size.largestBox(tick.current(), box.now()));
        } else {
            find(tick, tick.collision());
        }
    }

    public void tickSimulated(Tick tick) {
        lastSent = tick.positionSent();
        move.nextTick();
        boolean onFoot = !tick.mover().vehicle() && !tick.spawn().newPlayer();
        entityContacts.tickSimulated(box, onFoot && !meetsNoBlock(tick));
    }

    private static boolean meetsNoBlock(Tick tick) {
        return tick.spectator().isTrue() || tick.otherCamera().isTrue();
    }

    private void newPlayer(Tick tick) {
        tick.collision().newPlayer();
        insideBeforeSpectating.clear();
        loadingPush.clear();
    }

    private void applyLoading(Tick tick) {
        MutableBox accepted = size.largestBox(tick.current(), box.now());
        if (tick.spectator().isTrue()) {
            EntityContacts.clear(tick);
        } else {
            entityContacts.applyLoading(tick, accepted);
        }
        if (tick.teleports().teleported()) {
            loadingPush.clear();
        }
        insideBeforeSpectating.clear();
        tick.stuckBeforeSpectating(TriState.FALSE);
        move.support().within(accepted);
        loadingPush.tick(accepted, tick.collision());
    }

    private void applyUntouched(Tick tick, BlockCollision collision) {
        tick.stuckBeforeSpectating(TriState.FALSE);
        EntityContacts.clear(tick);
        tick.pose().crawling(pose.crawling(TriState.UNKNOWN));
        if (tick.spectator().isTrue()) {
            applySpectator(tick, collision);
        } else {
            collision.clear();
            poseCollision.applyUnseen();
        }
    }

    // Entity.updateFluidHeightAndDoFluidPushing, a spectator that does not fly swims up and slows in a fluid
    private void applySpectator(Tick tick, BlockCollision collision) {
        collision.clearBlocks();
        insideBeforeSpectating.include(collision.previousInside());
        updateBox(tick);
        box.maxHeight(Double.POSITIVE_INFINITY);
        collisionQuery.findPutBack(box, collision); // ClientLevel.syncBlockState, in any game mode
        box.mayBePutBack(collision.putBack());
        collisionQuery.findFluids(box, collision);
        collision.bubbleColumns().clear();
        poseCollision.find(tick, collision);
        poseCollision.applySpectator(tick);
    }

    private void find(Tick tick, BlockCollision collision) {
        updateBox(tick);
        findPutBack(tick, collision);
        collisionQuery.cache(box);
        updateMove(tick);
        findPose(tick, collision);
        collisionQuery.collect(box, move, collision);
        findStuckBeforeSpectating(tick, collision);
        if (tick.spin().mayHop()) {
            collisionQuery.findReentry(box, collision);
            collisionQuery.findHopCeiling(box, RiptideLaunch.HOP, collision);
            collisionQuery.findHopFluids(box, RiptideLaunch.HOP, collision);
        }
        findSuffocation(tick, collision);
        if (!tick.current().onGround() && !tick.teleports().teleported()) {
            collisionQuery.findFallReset(box, feetPath(tick), collision);
        }
        if (tick.previous().onGround()) {
            findCeiling(tick, collision);
        }
        colliders.collect(box, collision);
        stepUp.collect(tick, box, collision);
        if (tick.stayedLevel()) {
            findRiseStops(tick, collision);
        }
        if (tick.keys().mayHoldShift()) {
            findEdges(tick, collision);
        }
        entityContacts.applyTo(tick, box, collision);
        loadingPush.drain(collision.pushed());
        stepUp.collectLandingBeforePush(tick, box, collision);
        stepUp.collectStepWithPush(tick, box, collision);
        boolean entered = collision.pushed().isZero() && collisionQuery.entered(box);
        tick.enteredBlock(entered && !mayBePutInBlock(tick));
        collision.entered(entered);
        poseCollision.applyNext(tick, tick.enteredBlock() ? tick.previous() : tick.current());
        collisionQuery.clearCache();
    }

    // ClientLevel.syncBlockState, which may put the player into a block they placed since
    private void findPutBack(Tick tick, BlockCollision collision) {
        collisionQuery.findPutBack(box, collision);
        box.mayBePutBack(collision.putBack());
        if (!collision.putBack().isZero()) {
            tick.insidePlacement(true);
        }
    }

    // Entity.stuckSpeedMultiplier stays until the first move that is no spectator's
    private void findStuckBeforeSpectating(Tick tick, BlockCollision collision) {
        tick.stuckBeforeSpectating(insideBeforeSpectating.stuck().and(TriState.UNKNOWN));
        collision.previousInside().mayStillHold(insideBeforeSpectating);
        if (tick.spectator().isFalse()) {
            insideBeforeSpectating.clear();
        } else {
            insideBeforeSpectating.include(collision.previousInside());
        }
    }

    // a spectator and a passenger are, one that wakes up is not
    private boolean mayBePutInBlock(Tick tick) {
        UncheckedReason reason = uncheckedTicks.reason(tick);
        return reason != null && reason != UncheckedReason.BED;
    }

    private void updateBox(Tick tick) {
        size.largestBox(tick.previous(), box.last());
        size.largestBox(tick.current(), box.now());
        size.smallestBox(tick.previous(), box.smallestLast());
        size.smallestBox(tick.current(), box.smallestNow());
        box.error(tick.positionSent() ? 0.0 : SentPosition.THRESHOLD);
        if (tick.vehicle().dismounted()) {
            box.startWithin(tick.vehicle().interpolation().movement());
        }
    }

    private void findPose(Tick tick, BlockCollision collision) {
        poseCollision.find(tick, collision);
        tick.pose().crawling(poseCollision.crawls(tick));
        size.lyingPose(pose.lying(collision.poses().swimming()));
        size.largestBox(tick.previous(), pose.tallest(), posed);
        box.maxHeight(posed.maxY() - posed.minY());
    }

    private void findSuffocation(Tick tick, BlockCollision collision) {
        size.largestBox(tick.previous(), pose.tallest(), posed);
        double width = posed.maxX() - posed.minX();
        collisionQuery.findSuffocation(box, posed, width, tick.insidePlacement(), collision);
    }

    private void findEdges(Tick tick, BlockCollision collision) {
        Span stepHeight = tick.attributes().stepHeight();
        double moved = Math.max(Math.abs(tick.previousMovedX()), Math.abs(tick.previousMovedZ()));
        double push = moved + tick.knockbacks().maxSideways();
        if (tick.spin().launch().canBeTrue()) {
            push += tick.spin().strength().max();
        }
        collisionQuery.findEdges(box, stepHeight, push, tick.previous().onGround(), collision);
        colliders.collectEdges(box, stepHeight.max(), collision);
    }

    // a rise against a lower ceiling ahead may end at the height it began
    private void findCeiling(Tick tick, BlockCollision collision) {
        Knockbacks knockbacks = tick.knockbacks();
        boolean roaredBefore = tick.roar().y().max() > 0.0;
        if (roaredBefore
                || knockbacks.mayApply(Knockback.Kind.HOOK_PULL)
                || knockbacks.mayApply(Knockback.Kind.RAVAGER_ROAR)) {
            collision.lowerCeilingAhead(true);
            return;
        }
        double jump = tick.keys().mayHoldJump() ? Jump.maxFromGround(tick) : 0.0;
        double jumpOut = collision.wasInWater().canBeTrue() ? JumpOutOfFluid.JUMP_OUT : 0.0;
        double rise = Math.max(Math.max(jump, jumpOut), Math.max(knockbacks.maxUpward(), tick.carriedRise()));
        collision.ceilingSearch(rise);
        if (rise > 0.0 && tick.stayedLevel()) {
            collisionQuery.findLowerCeiling(box, rise, collision);
            colliders.collectLowerCeiling(box, rise, collision);
        }
    }

    private void findRiseStops(Tick tick, BlockCollision collision) {
        if (tick.keys().mayHoldJump()) {
            stepUp.collectRiseStops(tick, box, Jump.minPower(tick, 1.0F), Jump.maxFromGround(tick), collision);
        }
        if (collision.wasInWater().canBeTrue()) {
            stepUp.collectRiseStops(tick, box, JumpOutOfFluid.JUMP_OUT, JumpOutOfFluid.JUMP_OUT, collision);
        }
        stepUp.collectCarriedRiseStops(tick, box, collision);
    }

    private MutableBox feetPath(Tick tick) {
        Location from = tick.previous();
        Location to = tick.current();
        return path.between(from.x(), from.y(), from.z(), to.x(), to.y(), to.z());
    }

    private void updateMove(Tick tick) {
        Location from = tick.previous();
        Location to = tick.current();
        boolean unsentStart = !lastSent && !tick.teleports().teleported();
        double startError = unsentStart ? SentPosition.THRESHOLD : 0.0;
        move.from()
                .set(from.x(), from.y(), from.z(), from.x(), from.y(), from.z())
                .inflate(startError);
        box.includePutBack(move.from());
        move.to().set(to.x(), to.y(), to.z(), to.x(), to.y(), to.z()).inflate(box.error());
        move.onGround(to.onGround()).certain(true);
        if (tick.vehicle().dismounted()) {
            move.from().expand(tick.vehicle().interpolation().movement());
            move.supportBefore().within(box.last());
        }
    }

    public boolean fitsEveryPose() {
        return poseCollision.fitsEveryPose();
    }

    public boolean mayCrawl(SentPosition at) {
        return poseCollision.mayCrawl(at);
    }

    public boolean mayNotStand(SentPosition at) {
        return poseCollision.mayNotStand(at);
    }
}
