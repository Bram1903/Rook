/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.seek;

import ac.rook.core.replay.recording.order.OrderState;
import ac.rook.core.replay.world.RecordedWorld;

record Keyframe(long nanos, OrderState order, RecordedWorld world) {

    long memory() {
        return order.memory() + world.memory();
    }
}
