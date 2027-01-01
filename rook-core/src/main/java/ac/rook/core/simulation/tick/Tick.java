/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.result.offset.OffsetType;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.core.simulation.tick.modifier.MovementAttributes;
import ac.rook.core.simulation.tick.modifier.MovementEffects;
import ac.rook.core.simulation.tick.modifier.TickFluid;
import ac.rook.core.simulation.tick.player.PossibleInputs;
import ac.rook.core.simulation.tick.player.TickFlight;
import ac.rook.core.simulation.tick.player.TickPose;
import ac.rook.core.simulation.tick.player.TickSpin;
import ac.rook.core.simulation.tick.player.TickSprint;
import ac.rook.core.simulation.tick.position.ClientPlacements;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.tick.position.TickSpawn;
import ac.rook.core.simulation.tick.position.TickTeleports;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.inside.InsideBlocks;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class Tick {

    private static final double MAX_FALL = 4.0; // LivingEntity.travelInAir, 0.08 a tick against a drag of 0.98
    private static final double FLUID_PULL = 0.1; // BubbleColumnBlock.entityInside, FluidState.getFlow

    private final Location beforePrevious = new Location();
    private final Location previous = new Location();
    private final Location current = new Location();
    private final TickSpawn spawn = new TickSpawn();
    private final TickTeleports teleports = new TickTeleports();
    private final TickPose pose = new TickPose();

    private final PossibleInputs keys = new PossibleInputs();
    private final PossibleInputs previousKeys = new PossibleInputs();
    private final Span itemUseSpeed = new Span(0.2F);

    private final EntityPush entityPush = new EntityPush();
    private final Area roar = new Area().set(0.0, 0.0, 0.0);

    private final MovementAttributes attributes = new MovementAttributes();
    private final MovementEffects effects = new MovementEffects();
    private final TickVehicle vehicle = new TickVehicle();
    private final TickFlight flight = new TickFlight();
    private final TickSprint sprint = new TickSprint();
    private final TickSpin spin = new TickSpin();
    private final TickFluid fluid = new TickFluid();

    private final Knockbacks knockbacks = new Knockbacks();
    private final BlockCollision collision = new BlockCollision();
    private final ClientPlacements placements = new ClientPlacements();

    private final Area deniedMovement = new Area().set(0.0, 0.0, 0.0); // of the tick before, which the client did make
    private boolean positionSent = true;
    private boolean roseIntoAir;
    private boolean groundMayChangeUnsent;
    private double carriedRise;
    private double carriedFall;
    private boolean exempt;
    private boolean flightUnchecked;
    private int unmitigatedTypes;
    private TriState otherCamera = TriState.FALSE;
    private boolean cameraReturned; // from another entity, which leaves the ground and pose of the client unsent
    private TriState removed = TriState.FALSE;
    private TriState stuckBeforeSpectating = TriState.FALSE;

    private TriState usingItem = TriState.FALSE;
    private TriState attackSlowed = TriState.FALSE;
    private int minJumpDelay;

    private Mover mover = Mover.PLAYER;
    private boolean startSent = true;
    private TriState spectator = TriState.FALSE;
    private boolean insidePlacement;
    private boolean enteredBlock; // where no move of vanilla ends, so it is still where it started
    private TriState hitWall = TriState.UNKNOWN;
    private boolean pushSentInTick;
    private boolean entitiesTicked = true;

    public boolean horizontalCollision() {
        return current.horizontalCollision() && collision.mayHitWall();
    }

    // Entity.move stops an axis only with Entity.horizontalCollision, which a move by a block writes again
    public boolean hitNoWall() {
        return hitWall.isFalse() && !mover.vehicle() && collision.pushed().isZero();
    }

    // Entity.stuckSpeedMultiplier, which also takes the velocity after the move. Player.makeStuckInBlock leaves it out
    // for a player flying as it touched the block
    public TriState stuck() {
        InsideBlocks inside = collision.previousInside();
        if (mover == Mover.PLAYER) {
            // Entity.move leaves the multiplier alone where a spectator passes through
            TriState stuck = inside.stuck()
                    .and(flight.wasFlyingInTravel().not())
                    .and(spectator.not())
                    .or(stuckBeforeSpectating);
            return vehicle.dismounted() ? stuck.and(TriState.UNKNOWN) : stuck; // the last move was of its mount
        }
        if (!mover.living()) {
            return inside.stuckNonLiving();
        }
        // LivingEntity.aiStep, where no block takes hold of a mount until it is ridden
        return vehicle.mounting() ? inside.stuck().and(TriState.UNKNOWN) : inside.stuck();
    }

    public TriState travelsInWater() {
        return collision.water().touches().and(standsOnLava().not());
    }

    public TriState travelsInLava() {
        return collision.lava().touches().and(standsOnLava().not());
    }

    // LivingEntity.shouldTravelInFluid, where a strider whose feet are in lava walks through any fluid
    private TriState standsOnLava() {
        return mover == Mover.STRIDER ? collision.lavaAtFeet() : TriState.FALSE;
    }

    // Strider.floatStrider, which puts it on the ground however it moved
    public boolean putOnLava() {
        return mover == Mover.STRIDER
                && current.onGround()
                && collision.lavaAtTickEnd().canBeTrue();
    }

    // LocalPlayer.sendPosition, with the camera on another entity in the last tick or in this one
    public boolean movedUnseen() {
        return cameraReturned || otherCamera.canBeTrue();
    }

    public boolean mayPushOff() {
        return previous.onGround() && !roseIntoAir;
    }

    // also from a step up into the air, which nothing jumps off
    public boolean roseFromGround() {
        return previous.onGround() && movedY() > SentPosition.THRESHOLD;
    }

    // off the ground and just as high, as Entity.collide leaves a rise into a lower ceiling ahead
    public boolean stayedLevel() {
        return previous.onGround()
                && (!current.onGround() || putOnLava())
                && Math.abs(movedY()) <= Offsets.TOLERANCE + SentPosition.THRESHOLD;
    }

    // LocalPlayer.aiStep ends a flight on the ground
    public boolean fliesAllowed() {
        return mover == Mover.PLAYER
                && flight.allowed()
                && (flight.flying().isTrue() || flight.stoppedFlying())
                && !(previous.onGround() && current.onGround());
    }

    public boolean roseLanding() {
        return !previous.onGround() && current.onGround() && movedY() > 0.0;
    }

    public double maxFall() {
        boolean fallKnown = mover == Mover.PLAYER
                && flight.flying().isFalse()
                && !flight.wasBoosted()
                && spin.launch().isFalse()
                && startSent
                && !teleports.wasTeleported()
                && !vehicle.dismounted()
                && knockbacks.count() == 0
                && collision.pushed().isZero();
        if (!fallKnown) {
            return MAX_FALL;
        }
        return Math.max(0.0, beforePrevious.y() - previous.y())
                + attributes.gravity().max()
                + FLUID_PULL;
    }

    public double previousMovedX() {
        return previous.x() - beforePrevious.x();
    }

    public double previousMovedZ() {
        return previous.z() - beforePrevious.z();
    }

    public double movedX() {
        return current.x() - previous.x();
    }

    public double movedY() {
        return current.y() - previous.y();
    }

    public double movedZ() {
        return current.z() - previous.z();
    }

    public boolean unmitigated(OffsetType type) {
        return (unmitigatedTypes & 1 << type.ordinal()) != 0;
    }
}
