/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.local;

import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SizeLimitTest {

    private static final long MIB = 1L << 20;
    private static final UUID STEVE = new UUID(1, 1);
    private static final UUID ALEX = new UUID(2, 2);

    private final SizeLimit limit = new SizeLimit();
    private final RecordingId steve = recording("20261216-100000-Steve-flagged", STEVE);
    private final RecordingId alex = recording("20261217-100000-Alex-flagged", ALEX);
    private final RecordingId saved = recording("20261219-100000-Steve-punished", STEVE);

    @Test
    void removesTheLargestOfThePlayerAndThenTheOldestOfAll() {
        limit.add(saved, 40 * MIB);
        limit.add(steve, 70 * MIB);
        limit.add(alex, 40 * MIB);

        assertThat(limit.removeOverLimits(saved, 60 * MIB, _ -> true)).containsExactly(steve, alex);
        assertThat(limit.removeOverLimits(saved, 60 * MIB, _ -> true)).isEmpty();
    }

    @Test
    void thePassEachSecondHasNoLimitOfAPlayer() {
        limit.add(steve, 70 * MIB);
        limit.add(saved, 40 * MIB);

        assertThat(limit.removeOverLimit(4096 * MIB, _ -> true)).isEmpty();
    }

    @Test
    void aFileDeletedOutsideRookCountsNoLongerInsteadOfAnother() {
        limit.add(steve, 40 * MIB);
        limit.add(alex, 40 * MIB);

        assertThat(limit.removeOverLimit(60 * MIB, recording -> !recording.equals(alex)))
                .isEmpty();
    }

    @Test
    void aFloodRemovesItselfAndNotWhatThePlayerWasRecordedFor() {
        for (int hour = 10; hour < 13; hour++) {
            limit.add(flagged(hour), 4 * MIB);
        }

        limit.add(flagged(13), 106 * MIB);
        assertThat(removedBySaving(flagged(13))).isEmpty();
        limit.add(flagged(14), 105 * MIB);
        assertThat(removedBySaving(flagged(14))).containsExactly(flagged(13));
        limit.add(flagged(15), 4 * MIB);
        assertThat(removedBySaving(flagged(15))).containsExactly(flagged(14));
    }

    @Test
    void ofFilesOfOneSizeTheOldestGoes() {
        for (int hour = 10; hour < 13; hour++) {
            limit.add(flagged(hour), 40 * MIB);
        }

        assertThat(removedBySaving(flagged(12))).containsExactly(flagged(10));
    }

    @Test
    void aFloodRemovesNothingOfAnotherPlayer() {
        limit.add(alex, 90 * MIB);
        limit.add(flagged(13), 106 * MIB);
        limit.add(flagged(14), 106 * MIB);

        assertThat(removedBySaving(flagged(14))).containsExactly(flagged(13));
    }

    // its name says when it started
    @Test
    void aLongRecordingJustSavedStaysWhereTheFolderIsFull() {
        limit.add(alex, 40 * MIB);
        limit.add(steve, 40 * MIB);

        assertThat(limit.removeOverLimits(steve, 60 * MIB, _ -> true)).containsExactly(alex);
        assertThat(limit.removeOverLimit(60 * MIB, _ -> true)).isEmpty();
    }

    @Test
    void manyDisconnectedPlayersRemoveTheirOwnBeforeWhatAnotherWasPunishedFor() {
        limit.add(recording("20261201-100000-Steve-punished", STEVE), 30 * MIB);
        List<RecordingId> removed = new ArrayList<>();
        for (int other = 10; other < 60; other++) {
            RecordingId each = recording("20261219-1100" + other + "-Other-disconnected", new UUID(3, other));
            limit.add(each, 99 * MIB);
            removed.addAll(limit.removeOverLimits(each, 4096 * MIB, _ -> true));
        }

        assertThat(removed)
                .hasSize(9)
                .allMatch(recording -> recording.name().word().equals("disconnected"));
    }

    @Test
    void theOldestPunishedGoesOnceOnlyPunishedAreLeft() {
        RecordingId first = recording("20261201-100000-Steve-punished", STEVE);
        limit.add(first, 40 * MIB);
        limit.add(alex, 10 * MIB);
        limit.add(saved, 40 * MIB);

        assertThat(limit.removeOverLimit(60 * MIB, _ -> true)).containsExactly(alex, first);
    }

    private List<RecordingId> removedBySaving(RecordingId recording) {
        return limit.removeOverLimits(recording, 4096 * MIB, _ -> true);
    }

    private static RecordingId flagged(int hour) {
        return recording("20261219-" + hour + "0000-Steve-flagged", STEVE);
    }

    private static RecordingId recording(String name, UUID uniqueId) {
        return new RecordingId(RecordingName.of(name).orElseThrow(), RecordingKind.AUTOMATIC, uniqueId);
    }
}
