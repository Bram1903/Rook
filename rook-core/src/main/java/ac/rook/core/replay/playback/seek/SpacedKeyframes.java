/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.seek;

import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

// further apart in a long recording, and in one whose world takes much memory
final class SpacedKeyframes {

    private static final long MIN_SPACING_NANOS = TimeUnit.SECONDS.toNanos(10);
    private static final int MAX_KEYFRAMES = 240;
    private static final long MAX_BYTES = 256L << 20;

    private final NavigableMap<Long, Keyframe> byTime = new TreeMap<>();
    private long bytes;

    @Getter
    private long spacingNanos = MIN_SPACING_NANOS;

    void add(Keyframe keyframe) {
        byTime.put(keyframe.nanos(), keyframe);
        bytes += keyframe.memory();
        if (byTime.size() > MAX_KEYFRAMES || bytes > MAX_BYTES) {
            removeEverySecond();
            spacingNanos *= 2;
        }
    }

    Optional<Keyframe> before(long nanos) {
        return Optional.ofNullable(byTime.floorEntry(nanos)).map(Map.Entry::getValue);
    }

    private void removeEverySecond() {
        List<Long> times = List.copyOf(byTime.keySet());
        for (int index = 0; index < times.size(); index += 2) {
            bytes -= byTime.remove(times.get(index)).memory();
        }
    }
}
