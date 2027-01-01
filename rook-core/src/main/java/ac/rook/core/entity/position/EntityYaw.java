/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.world.entity.movement.Relative;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class EntityYaw {

    private static final long AT_REST_FROM_START = Long.MIN_VALUE;
    private static final long STILL_INTERPOLATING = Long.MAX_VALUE - 1;

    @Getter
    private final YawRange range = new YawRange();

    private final YawRange interpolated = new YawRange();
    private float target;
    private boolean targetKnown;
    private boolean atTarget;
    private long atRestSince = AT_REST_FROM_START;

    void added(float yaw) {
        target = yaw;
        targetKnown = true;
        atTarget = true;
        range.set(yaw);
    }

    void update(EntityUpdate update, boolean wasAtRest, long tick) {
        if (wasAtRest) {
            rest(tick);
        }
        switch (update) {
            case EntityUpdate.Move move -> rotateTo(move.rotation());
            case EntityUpdate.SteppedMove move -> rotateTo(move.rotation());
            case EntityUpdate.Rotate rotate -> rotateTo(rotate.rotation());
            case EntityUpdate.Sync sync -> rotateTo(sync.rotation());
            case EntityUpdate.Teleport teleport -> teleported(teleport);
            case EntityUpdate.SetPos _, EntityUpdate.OfFlight _ -> {}
            case EntityUpdate.MinecartSteps steps -> {
                for (int step = 0; step < steps.size(); step++) {
                    rotateTo(steps.yaw(step));
                }
            }
        }
    }

    private void rotateTo(@Nullable Rotation rotation) {
        if (rotation != null) {
            rotateTo(rotation.yaw());
        }
    }

    private void rotateTo(float yaw) {
        target = yaw;
        targetKnown = true;
        atTarget = false;
        range.rotateTo(yaw);
    }

    private void teleported(EntityUpdate.Teleport teleport) {
        if (!teleport.relatives().contains(Relative.YAW)) {
            rotateTo(teleport.rotation());
            return;
        }
        targetKnown = false;
        atTarget = false;
        range.unknown();
    }

    void unknown() {
        interpolated.unknown();
        atRestSince = STILL_INTERPOLATING;
        targetKnown = false;
        range.unknown();
    }

    // the client may have ignored its last rotation
    public void resetTo(float yaw) {
        range.rotateTo(yaw);
        targetKnown = false;
    }

    public void rest(long tick) {
        if (targetKnown && !atTarget) {
            interpolated.set(range);
            atRestSince = tick;
            range.set(target);
            atTarget = true;
        }
    }

    YawRange tickBefore(long tick, YawRange into) {
        into.set(range);
        boolean wasAtRest = tick > atRestSince + 1;
        if (!wasAtRest) {
            into.include(interpolated);
        }
        return into;
    }
}
