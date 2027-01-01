/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player;

import ac.rook.core.entity.position.state.Sleeping;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class PlayerSleep {

    private final Flags flags;
    private final SplitState<Boolean> sleeping;
    private final boolean glidesInBed;
    private long previousChanges;
    private boolean wasCertain = true;
    private boolean wasUpdated;
    private boolean gliding;
    private boolean wasGliding;

    public PlayerSleep(Flags flags, Protocol protocol) {
        this.flags = flags;
        this.glidesInBed = !protocol.isAtLeast(Release.V1_21_5);
        this.sleeping = flags.sleeping();
    }

    public TriState applyTo(Tick tick) {
        wasGliding = gliding;
        gliding = glidesInBed && flags.fallFlying().is(true).canBeTrue();
        TriState asleep = sleeping.is(true);
        tick.pose().sleeping(asleep);
        return asleep;
    }

    // LivingEntity.onSyncedDataUpdated puts a player who falls asleep on the bed, and stopSleeping one who wakes up
    // beside it. A knockback moves it from there in the same tick
    public void applyBed(Tick tick) {
        boolean certain = sleeping.certain();
        boolean changed = !certain || !wasCertain || sleeping.changes() != previousChanges;
        wasCertain = certain;
        // one put to bed while its level loads sends that place in its first tick
        boolean unsent = tick.spawn().newPlayer() && tick.pose().sleeping().canBeTrue();
        previousChanges = unsent ? previousChanges : sleeping.changes();
        double rise = Math.max(tick.carriedRise(), tick.knockbacks().maxUpward());
        boolean updated = changed && nextToBed(tick.current(), rise);
        if (updated && !wasUpdated) {
            tick.pose().speedToBed(Math.max(tick.carriedRise(), tick.carriedFall()));
        }
        wasUpdated = updated;
        tick.pose().sleepUpdated(updated);
    }

    // Player.updatePlayerPose, before 1.21.5 a glide goes ahead of the sleep
    public boolean mayGlide() {
        return gliding || wasGliding;
    }

    // a client put on the bed keeps its motion, as in a jump
    private boolean nextToBed(Location at, double rise) {
        BlockPosition bed = flags.bed();
        if (bed == null) {
            return false;
        }
        Box standUp = Sleeping.findStandUpPosition(bed);
        return at.x() >= standUp.minX()
                && at.x() <= standUp.maxX()
                && at.y() >= standUp.minY()
                && at.y() <= standUp.maxY() + rise
                && at.z() >= standUp.minZ()
                && at.z() <= standUp.maxZ();
    }
}
