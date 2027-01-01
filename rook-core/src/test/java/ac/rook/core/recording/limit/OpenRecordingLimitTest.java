/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.limit;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class OpenRecordingLimitTest {

    private static final long MIB = 1L << 20;
    private static final OpenRecordingLimit STANDARD = new OpenRecordingLimit(2048 * MIB);

    @Test
    void stopsNothingWhileEveryOpenRecordingFits() {
        List<Open> open = List.of(new Open("a", 1000 * MIB, false), new Open("b", 1048 * MIB, false));

        assertThat(STANDARD.stops(open, Open::size, Open::flagged)).isEmpty();
    }

    @Test
    void stopsTheLargestWithNoFlagFirstThenTheLargestOfTheRestUntilTheRestFit() {
        Open small = new Open("small", 300 * MIB, false);
        Open large = new Open("large", 700 * MIB, false);
        Open flaggedLargest = new Open("flagged largest", 900 * MIB, true);
        Open flagged = new Open("flagged", 600 * MIB, true);
        List<Open> open = List.of(small, flaggedLargest, large, flagged);

        assertThat(STANDARD.stops(open, Open::size, Open::flagged)).containsExactly(large);
        assertThat(new OpenRecordingLimit(800 * MIB).stops(open, Open::size, Open::flagged))
                .containsExactly(large, small, flaggedLargest);
    }

    // a held file is all that is left of a recording that ended, so it frees the disk before a running one is stopped
    @Test
    void stopsHeldRecordingsWithNoFlagBeforeAnyThatRuns() {
        Open running = new Open("running", 900 * MIB, false);
        Open held = new Open("held", 128 * MIB, false);
        Open heldSmall = new Open("held small", 100 * MIB, false);
        Open heldFlagged = new Open("held flagged", 128 * MIB, true);
        Open flagged = new Open("flagged", 1000 * MIB, true);
        List<Open> open = List.of(running, flagged, heldFlagged, heldSmall, held);
        Set<Open> heldOnes = Set.of(held, heldSmall, heldFlagged);

        assertThat(STANDARD.stops(open, Open::size, Open::flagged, heldOnes::contains))
                .containsExactly(held, heldSmall);
        assertThat(new OpenRecordingLimit(1100 * MIB).stops(open, Open::size, Open::flagged, heldOnes::contains))
                .containsExactly(held, heldSmall, running, flagged);
    }

    @Test
    void readsEachSizeOnce() {
        int[] reads = new int[1];
        List<Open> open = List.of(new Open("a", 2000 * MIB, false), new Open("b", 1000 * MIB, false));

        STANDARD.stops(
                open,
                recording -> {
                    reads[0]++;
                    return recording.size();
                },
                Open::flagged);

        assertThat(reads[0]).isEqualTo(2);
    }

    private record Open(String name, long size, boolean flagged) {}
}
