/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.limit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

public record OpenRecordingLimit(long maxBytes) {

    public <T> List<T> stops(List<T> open, ToLongFunction<T> sizes, Predicate<T> flagged) {
        return stops(open, sizes, flagged, recording -> false);
    }

    // a held recording has ended and only its file is left: without a detection it goes before any that still runs
    public <T> List<T> stops(List<T> open, ToLongFunction<T> sizes, Predicate<T> flagged, Predicate<T> held) {
        Map<T, Long> sizeOf = new IdentityHashMap<>();
        List<T> heldRecordings = new ArrayList<>();
        List<T> otherRecordings = new ArrayList<>();
        List<T> flaggedRecordings = new ArrayList<>();
        long total = 0;
        for (T recording : open) {
            long size = sizes.applyAsLong(recording);
            sizeOf.put(recording, size);
            total += size;
            if (flagged.test(recording)) {
                flaggedRecordings.add(recording);
            } else {
                (held.test(recording) ? heldRecordings : otherRecordings).add(recording);
            }
        }
        if (total <= maxBytes) {
            return new ArrayList<>();
        }
        Comparator<T> largestFirst = Comparator.<T>comparingLong(sizeOf::get).reversed();
        heldRecordings.sort(largestFirst);
        otherRecordings.sort(largestFirst);
        flaggedRecordings.sort(largestFirst);
        List<T> stopOrder = new ArrayList<>(heldRecordings);
        stopOrder.addAll(otherRecordings);
        stopOrder.addAll(flaggedRecordings);
        return stopsToFit(stopOrder, sizeOf, total);
    }

    private <T> List<T> stopsToFit(List<T> stopOrder, Map<T, Long> sizes, long total) {
        List<T> stops = new ArrayList<>();
        long left = total;
        for (T largest : stopOrder) {
            if (left <= maxBytes) {
                break;
            }
            stops.add(largest);
            left -= sizes.get(largest);
        }
        return stops;
    }
}
