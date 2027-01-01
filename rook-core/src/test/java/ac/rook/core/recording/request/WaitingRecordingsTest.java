/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.request;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WaitingRecordingsTest {

    private static final RecordingRequest LEGIT = new RecordingRequest(RecordingLabel.LEGIT, "Staff");
    private static final RecordingRequest UNKNOWN = new RecordingRequest(RecordingLabel.UNKNOWN, "Staff");
    private static final UUID PLAYER = new UUID(5, 6);

    @Test
    void aStartIsTakenOnceByItsNameWithinTwoMinutes() {
        WaitingRecordings waiting = new WaitingRecordings();
        waiting.start("Steve", LEGIT, 1_000);

        assertThat(waiting.take("steve", 1_000 + WaitingRecordings.START_NANOS - 1))
                .isEqualTo(LEGIT);
        assertThat(waiting.take("Steve", 1_000)).isNull();
    }

    @Test
    void aStartPastTwoMinutesIsGone() {
        WaitingRecordings waiting = new WaitingRecordings();
        waiting.start("Steve", LEGIT, 1_000);

        assertThat(waiting.waiting(1_000)).hasSize(1);
        assertThat(waiting.waiting(1_000 + WaitingRecordings.START_NANOS)).isEmpty();
        assertThat(waiting.take("Steve", 1_000 + WaitingRecordings.START_NANOS)).isNull();
    }

    @Test
    void aShadowWaitsForThePlayerToLeaveThenAMinuteForTheirNextSession() {
        WaitingRecordings waiting = new WaitingRecordings();
        waiting.shadow(PLAYER, "Steve", UNKNOWN);

        assertThat(waiting.take("Steve", 0)).isNull();
        waiting.left(PLAYER, 5_000);
        assertThat(waiting.shadows()).isEmpty();
        assertThat(waiting.take("Steve", 5_000 + WaitingRecordings.SHADOW_NANOS - 1))
                .isEqualTo(UNKNOWN);

        waiting.shadow(PLAYER, "Steve", UNKNOWN);
        waiting.left(PLAYER, 5_000);
        assertThat(waiting.take("Steve", 5_000 + WaitingRecordings.SHADOW_NANOS))
                .isNull();
    }

    @Test
    void cancelDropsAStartAndAKickDropsAShadow() {
        WaitingRecordings waiting = new WaitingRecordings();
        waiting.start("Steve", LEGIT, 0);
        waiting.shadow(PLAYER, "Alex", UNKNOWN);

        assertThat(waiting.cancel("STEVE")).isTrue();
        assertThat(waiting.cancel("Steve")).isFalse();
        assertThat(waiting.cancelShadow(PLAYER)).isTrue();
        waiting.left(PLAYER, 0);
        assertThat(waiting.take("Alex", 0)).isNull();
    }
}
