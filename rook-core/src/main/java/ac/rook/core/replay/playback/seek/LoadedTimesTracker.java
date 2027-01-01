/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.seek;

import ac.rook.core.replay.world.RecordedWorld;

final class LoadedTimesTracker {

    private static final int CHUNKS_AROUND_PLAYER = 9; // 3 by 3
    private static final long NONE = Long.MIN_VALUE;

    private final LoadedTimes times = new LoadedTimes();
    private long placedNanos = NONE;
    private long loadedNanos = NONE;

    void update(RecordedWorld world, long nanos) {
        int chunks = world.chunksAroundPlayer();
        if (placedNanos == NONE && world.playerPosition().isPresent()) {
            placedNanos = nanos;
        }
        if (loadedNanos == NONE && chunks == CHUNKS_AROUND_PLAYER) {
            loadedNanos = nanos;
        } else if (loadedNanos != NONE && chunks == 0) {
            times.add(loadedNanos, nanos - 1);
            loadedNanos = NONE;
        }
    }

    // a player who never had all of it is shown from their first position on
    LoadedTimes end(long nanos) {
        if (loadedNanos != NONE) {
            times.add(loadedNanos, nanos);
        } else if (times.isEmpty() && placedNanos != NONE) {
            times.add(placedNanos, nanos);
        }
        return times;
    }
}
