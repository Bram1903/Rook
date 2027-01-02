/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.pose;

import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.data.field.entity.Pose;

import java.util.function.Predicate;

public final class PlayerPose {

    private static final Predicate<Pose> CROUCHING = pose -> pose == Pose.CROUCHING;
    private static final Predicate<Pose> SWIMMING = pose -> pose == Pose.SWIMMING;
    private static final Predicate<Pose> FALL_FLYING = pose -> pose == Pose.FALL_FLYING;
    private static final Predicate<Pose> FLAT =
            pose -> pose == Pose.SWIMMING || pose == Pose.FALL_FLYING || pose == Pose.SPIN_ATTACK;
    // Player.POSES, Avatar's from 1.21.9
    private static final Predicate<Pose> DEAD_OR_SLEEPING = pose -> pose == Pose.DYING || pose == Pose.SLEEPING;

    private final SplitState<Pose> pose;
    private final Vehicle vehicle;
    private long previousChanges;
    private boolean wasCertain = true;
    private long previousRides;
    private boolean rideWasCertain = true;
    private boolean lyingSent;
    private boolean lying;
    private Pose tallest = Pose.STANDING;
    private Pose nextTallest = Pose.STANDING;
    private TriState crawling = TriState.UNKNOWN;
    private boolean crawlingChosen;
    private boolean nextCrawlingChosen;
    private boolean nextUnchanged;

    public PlayerPose(SplitState<Pose> pose, Vehicle vehicle) {
        this.pose = pose;
        this.vehicle = vehicle;
    }

    // SynchedEntityData sets a pose the server sent at once, ahead of the pick
    public boolean mayBeFlat() {
        return pose.matches(FLAT).canBeTrue();
    }

    public boolean mayBeCrouching() {
        return pose.matches(CROUCHING).canBeTrue();
    }

    public void applyTo(Tick tick) {
        boolean certain = pose.certain();
        boolean updated = !certain || !wasCertain || pose.changes() != previousChanges;
        // one the client may have had for a tick is no update any more
        TriState sent = TriState.of(updated).and(wasCertain ? TriState.TRUE : TriState.UNKNOWN);
        previousChanges = pose.changes();
        wasCertain = certain;
        lyingSent = updated && pose.matches(DEAD_OR_SLEEPING).canBeTrue();
        tick.pose().swimming(sent.and(pose.matches(SWIMMING)));
        tick.pose().fallFlying(sent.and(pose.matches(FALL_FLYING)));
        tick.pose().slowed(TriState.UNKNOWN);
        // ClientPacketListener.handleRespawn gives a new player the pose of the one before it, or none
        boolean mayHaveStood = updated || mayHaveMounted() || tick.spawn().firstMove();
        tick.pose().updated(mayHaveStood);
        tallest = mayHaveStood ? Pose.STANDING : nextTallest;
        nextTallest = Pose.STANDING;
        crawlingChosen = nextCrawlingChosen;
        nextCrawlingChosen = false;
        tick.pose().unchanged(nextUnchanged);
        nextUnchanged = false;
    }

    // Entity.startRiding stands the player up, who may be off again before its next tick
    private boolean mayHaveMounted() {
        boolean certain = vehicle.certain();
        boolean changed = !certain || !rideWasCertain || vehicle.changes() != previousRides;
        previousRides = vehicle.changes();
        rideWasCertain = certain;
        return changed;
    }

    // Player.updatePlayerPose chose it at the end of the last tick, in the blocks of then
    public TriState crawling(TriState now) {
        return crawlingChosen ? crawling : now;
    }

    public void nextCrawling(TriState chosen) {
        crawling = chosen;
        nextCrawlingChosen = true;
    }

    // Player.updatePlayerPose changes none where a swimmer does not fit
    public void nextUnchanged(TriState fitsSwimming) {
        nextUnchanged = fitsSwimming.canBeFalse();
    }

    // Player.updatePlayerPose
    public boolean lying(TriState fitsSwimming) {
        lying = lyingSent || lying && fitsSwimming.canBeFalse();
        return lying;
    }

    // the tallest pose the player may have until Player.updatePlayerPose runs again at the end of this tick
    public Pose tallest() {
        return tallest;
    }

    public void nextTallest(Pose pose) {
        nextTallest = pose;
    }
}
