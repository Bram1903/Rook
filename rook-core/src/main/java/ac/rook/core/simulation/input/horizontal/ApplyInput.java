/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.horizontal;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;

public final class ApplyInput {

    public static final float USING_ITEM_SPEED_FACTOR = 0.2F; // LocalPlayer.USING_ITEM_SPEED_FACTOR
    private static final float INPUT_FRICTION = 0.98F; // LivingEntity.applyInput
    private static final float MIN_LENGTH = 1.0E-4F; // Vec2.normalized

    private final boolean squareMovement;
    private float xxa;
    private float zza;

    public ApplyInput(Protocol protocol) {
        this.squareMovement = protocol.isAtLeast(Release.V1_21_5);
    }

    public void apply(Tick tick, Branch branch) {
        Span useSpeed = tick.itemUseSpeed();
        Span sneakingSpeed = tick.attributes().sneakingSpeed();
        apply(branch, (float) useSpeed.min(), (float) sneakingSpeed.min());
        float minXxa = xxa;
        float minZza = zza;
        apply(branch, (float) useSpeed.max(), (float) sneakingSpeed.max());
        branch.input(minXxa, minZza, xxa, zza);
    }

    private void apply(Branch branch, float useSpeed, float sneakingSpeed) {
        Input keys = branch.keys();
        float left = impulse(keys.left(), keys.right());
        float forward = impulse(keys.forward(), keys.backward());
        if (squareMovement) {
            modifyInput(left, forward, branch.usingItem() ? useSpeed : 1.0F, branch.crouching() ? sneakingSpeed : 1.0F);
        } else {
            scaleImpulses(left, forward, branch.usingItem(), branch.crouching(), sneakingSpeed);
        }
    }

    private static float impulse(boolean positive, boolean negative) {
        if (positive == negative) {
            return 0.0F;
        }
        return positive ? 1.0F : -1.0F;
    }

    private void scaleImpulses(float left, float forward, boolean usingItem, boolean crouching, float sneakingSpeed) {
        if (usingItem) {
            left *= USING_ITEM_SPEED_FACTOR;
            forward *= USING_ITEM_SPEED_FACTOR;
        }
        if (crouching) {
            left *= sneakingSpeed;
            forward *= sneakingSpeed;
        }
        xxa = left * INPUT_FRICTION;
        zza = forward * INPUT_FRICTION;
    }

    private void modifyInput(float left, float forward, float useSpeed, float sneakingSpeed) {
        float length = (float) Math.sqrt(left * left + forward * forward);
        if (length < MIN_LENGTH) {
            xxa = 0.0F;
            zza = 0.0F;
            return;
        }
        float x = left / length * INPUT_FRICTION * useSpeed * sneakingSpeed;
        float y = forward / length * INPUT_FRICTION * useSpeed * sneakingSpeed;
        float modifiedLength = (float) Math.sqrt(x * x + y * y);
        if (modifiedLength <= 0.0F) {
            xxa = 0.0F;
            zza = 0.0F;
            return;
        }
        float directionX = x * (1.0F / modifiedLength);
        float directionY = y * (1.0F / modifiedLength);
        float squared = Math.min(modifiedLength * distanceToUnitSquare(directionX, directionY), 1.0F);
        xxa = directionX * squared;
        zza = directionY * squared;
    }

    private static float distanceToUnitSquare(float directionX, float directionY) {
        float x = Math.abs(directionX);
        float y = Math.abs(directionY);
        float tan = y > x ? x / y : y / x;
        return (float) Math.sqrt(1.0F + tan * tan);
    }
}
