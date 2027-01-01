/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move.input;

import lombok.Getter;

@Getter
public final class RidingJump {

    private static final int FULL_POWER = 90; // PlayerRideableJumping.getPlayerJumpPendingScale
    private static final int MIN_POWER = -100; // LocalPlayer.aiStep, jumpRidingTicks
    private static final float MIN_SCALE = 0.4F; // PlayerRideableJumping.getPlayerJumpPendingScale
    private static final float SCALE_BY_POWER = 0.4F; // PlayerRideableJumping.getPlayerJumpPendingScale

    private float scale; // AbstractHorse.onPlayerJump, never below zero
    private float nautilusScale;
    private long sentIn = -1;

    public void sent(int power, long tick) {
        this.scale = scale(Math.max(power, 0));
        this.nautilusScale = scale(Math.max(power, MIN_POWER));
        this.sentIn = tick;
    }

    private static float scale(int power) {
        return power >= FULL_POWER ? 1.0F : MIN_SCALE + SCALE_BY_POWER * power / FULL_POWER;
    }
}
