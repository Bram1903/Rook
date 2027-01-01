/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move.input;

import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

// LocalPlayer.jumpRidingTicks, never below the client's: a mount that cannot jump leaves the count where it was
public final class JumpCharge {

    private static final int FULL_TICKS = 10;
    private static final int POWER_PER_TICK = 10;
    private static final int MIN_TICKS = -10; // LocalPlayer.aiStep, after a jump
    private static final int MAX_TICKS = 400; // the scale no longer changes
    private static final Set<Integer> POWERS = powers();

    private int maxTicks;
    private boolean wasHeld;

    @Getter
    private boolean tooStrong;

    public static boolean isPossible(int power) {
        return POWERS.contains(power);
    }

    public void sent(int power) {
        tooStrong = power > Math.min(maxTicks, FULL_TICKS) * POWER_PER_TICK;
        maxTicks = 0;
    }

    // LocalPlayer.aiStep starts at zero on each press, but only on a mount that can jump and has no cooldown
    public void tickEnd(boolean mayHoldJump, boolean pressStartsOver) {
        if (mayHoldJump && wasHeld) {
            maxTicks++;
        } else if (mayHoldJump && pressStartsOver) {
            maxTicks = 0;
        }
        wasHeld = mayHoldJump;
    }

    private static Set<Integer> powers() {
        Set<Integer> possible = new HashSet<>();
        for (int ticks = MIN_TICKS; ticks <= MAX_TICKS; ticks++) {
            // LocalPlayer.aiStep, jumpRidingScale
            float scale = ticks < FULL_TICKS ? ticks * 0.1F : 0.8F + 2.0F / (ticks - 9) * 0.1F;
            possible.add((int) Math.floor(scale * 100.0F));
        }
        return Set.copyOf(possible);
    }
}
