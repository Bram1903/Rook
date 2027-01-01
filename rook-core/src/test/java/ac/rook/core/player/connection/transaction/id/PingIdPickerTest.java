/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PingIdPickerTest {

    private final PingIdPicker picker = new PingIdPicker(new Random());

    @RepeatedTest(20)
    void picksIdsApartFromThoseOfOtherAnticheats() {
        PingIds ids = picker.current();
        assertThat(ids.range().overlaps(IdRange.SHORTS)).isFalse();
        assertThat(ids.range().overlaps(new IdRange(0xF555_0000, 0xF555_FFFF))).isFalse();
        assertThat(ids.range().contains(ids.id(1)) && ids.range().contains(ids.id(2)))
                .isTrue();
    }

    @RepeatedTest(20)
    void leavesAReservedRange() {
        IdRange half = new IdRange(Integer.MIN_VALUE, -1_000_000_000);
        picker.reserve(half);
        picker.reserve(new IdRange(-200_000_000, -500));
        assertThat(picker.current().range().overlaps(half)).isFalse();
    }

    @Test
    void throwsForARangeThatLeavesNoIds() {
        PingIds before = picker.current();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> picker.reserve(new IdRange(Integer.MIN_VALUE, Integer.MAX_VALUE)));
        assertThat(picker.current()).isEqualTo(before);
    }
}
