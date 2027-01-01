/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateScheduleTest {

    private final UpdateSchedule schedule = new UpdateSchedule(new Random(1));

    @Test
    void isWithinAMinuteThenEveryTwelveHoursAtARandomTime() {
        assertThat(schedule.firstDelay()).isLessThan(Duration.ofMinutes(1));
        assertThat(schedule.delayAfterSuccess())
                .isBetween(Duration.ofHours(12), Duration.ofHours(13))
                .isNotEqualTo(schedule.delayAfterSuccess());
    }

    @Test
    void doublesAfterEachFailureUpToTwelveHours() {
        for (int hours : new int[] {1, 2, 4, 8, 12, 12}) {
            assertThat(schedule.delayAfterFailure(Duration.ZERO)).isEqualTo(Duration.ofHours(hours));
        }
        schedule.delayAfterSuccess();
        assertThat(schedule.delayAfterFailure(Duration.ZERO)).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void isNeverSoonerThanTheDelayOfARateLimit() {
        assertThat(schedule.delayAfterFailure(Duration.ofHours(5))).isEqualTo(Duration.ofHours(5));
        assertThat(schedule.delayAfterFailure(Duration.ofMinutes(1))).isEqualTo(Duration.ofHours(2));
    }
}
