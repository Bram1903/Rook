/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.rotation;

import ac.rook.protocol.geometry.direction.Rotation;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// MultiPlayerGameMode.useItem sends the player's rotation with each use, and the tick's movement sends the same one
final class UseRotations {

    private final List<Rotation> thisTick = new ArrayList<>();

    void used(Rotation rotation) {
        if (thisTick.isEmpty() || !thisTick.getLast().equals(rotation)) {
            thisTick.add(rotation);
        }
    }

    @Nullable
    Rotation different(float yaw, float pitch, float yawRounding) {
        for (int index = 0; index < thisTick.size(); index++) {
            Rotation use = thisTick.get(index);
            if (Math.abs(use.yaw() - yaw) > yawRounding || use.pitch() != pitch) {
                return use;
            }
        }
        return null;
    }

    void tickEnd() {
        thisTick.clear();
    }
}
