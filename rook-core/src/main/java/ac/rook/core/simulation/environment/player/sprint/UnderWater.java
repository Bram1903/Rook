/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.sprint;

import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.SplitState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.core.world.collision.fluid.flow.FluidContact;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

// LocalPlayer.isUnderWater, Entity.updateSwimming
public final class UnderWater {

    private final PlayerSize size;
    private final SplitState<Boolean> swimming;
    private final boolean measuredAfterMove;
    private final boolean startsWithLastEye;
    private boolean wasEyeInWater = true;
    private boolean wasSwimming = true;
    private boolean wasFlat = true;

    public UnderWater(PlayerSize size, SplitState<Boolean> swimming, Protocol protocol) {
        this.size = size;
        this.swimming = swimming;
        this.measuredAfterMove = Fluids.allMeasuredAfterMove(protocol);
        this.startsWithLastEye = protocol.isBefore(Release.V26_4);
    }

    public void applyTo(Tick tick, boolean sentInFluid) {
        boolean walks = walks(tick);
        boolean mayEyeBeInWater = !walks || mayEyeBeInWater(tick);
        boolean maySwim = maySwim(tick, mayEyeBeInWater);
        boolean mayStartDry = maySwim && mayStartDry(tick);
        boolean mayHaveEntered =
                measuredAfterMove && tick.collision().wasInWater().canBeFalse();
        tick.fluid()
                .mayBeUnderWater(wasEyeInWater || mayHaveEntered && mayEyeBeInWater)
                .maySwim(maySwim)
                .mayStartDry(mayStartDry)
                .mayHaveSwum(wasSwimming);
        wasEyeInWater = mayEyeBeInWater;
        boolean touchesWater = tick.collision().water().touches().canBeTrue() || sentInFluid;
        wasSwimming = !rides(tick) && (!onFoot(tick) || mayStartDry || maySwim && touchesWater);
        if (!walks) {
            wasFlat = mayBeFlat(tick);
        }
    }

    // Entity.updateSwimming ends the swim of a passenger, and Player.updatePlayerPose lays none flat in a low space
    public static boolean rides(Tick tick) {
        return tick.mover().vehicle() || tick.vehicle().passenger().isTrue();
    }

    // Entity.updateSwimming
    private boolean maySwim(Tick tick, boolean mayEyeBeInWater) {
        boolean mayStart = wasEyeInWater || mayEyeBeInWater;
        boolean mayContinue = wasSwimming || swimming.is(true).canBeTrue();
        boolean sprints = tick.sprint()
                .sprinting()
                .or(tick.sprint().wasSprinting())
                .or(tick.sprint().stoppedAgain())
                .canBeTrue();
        return sprints && (mayStart || mayContinue);
    }

    // LocalPlayer.isUnderWater goes by where the eye was a tick ago, so a swim may start just out of the water
    private boolean mayStartDry(Tick tick) {
        BlockCollision collision = tick.collision();
        return startsWithLastEye
                && wasEyeInWater
                && collision.water().touches().canBeFalse()
                && collision.waterAtFeet().canBeTrue();
    }

    public boolean mayBeFlat() {
        return wasFlat || wasSwimming;
    }

    private boolean mayEyeBeInWater(Tick tick) {
        boolean mayBeFlat = mayBeFlat(tick);
        double eye = tick.previous().y() - SentPosition.THRESHOLD + size.minEye(mayBeFlat || wasFlat);
        wasFlat = mayBeFlat;
        FluidContact water = tick.collision().water();
        double maxSurface = Math.ceil(tick.previous().y() + water.height().max());
        return water.touches().canBeTrue() && eye <= maxSurface;
    }

    // Player.updatePlayerPose. A spin keeps its pose until the server ends it, which may be after its 20 ticks
    private boolean mayBeFlat(Tick tick) {
        BlockCollision collision = tick.collision();
        return wasSwimming
                || tick.spin().spinning()
                || tick.spin().wasAutoSpinAttack().canBeTrue()
                || tick.flight().wasFallFlying().or(tick.flight().fallFlying()).canBeTrue()
                || tick.pose().swimming().or(tick.pose().fallFlying()).canBeTrue()
                || !rides(tick) && collision.poses().crouching().canBeFalse();
    }

    private static boolean walks(Tick tick) {
        return onFoot(tick)
                && !tick.vehicle().dismounted()
                && tick.vehicle().passenger().isFalse();
    }

    private static boolean onFoot(Tick tick) {
        return !tick.mover().vehicle()
                && !tick.spawn().newPlayer()
                && tick.spectator().isFalse()
                && tick.otherCamera().isFalse();
    }
}
