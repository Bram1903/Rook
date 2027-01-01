/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import java.util.List;
import java.util.Random;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

class PingIdsTest {

    // Rook's own, and those older recordings have
    static final List<PingIds> IDS = List.of(
            new PingIdPicker(new Random()).current(),
            PingIds.read("0 -1 -1 -32768 32767"),
            PingIds.read("-11200 -32758 1 -32758 -420 Other"),
            PingIds.read("-178950000 -178920000 40503 -178978816 -178913281 Other"));

    @Test
    void countsDownAndWrapsBackPastIntegerMinValue() {
        long size = PingIds.STANDARD.range().size();
        assertThat(PingIds.STANDARD.id(1)).isEqualTo(-65_536);
        assertThat(PingIds.STANDARD.id(2)).isEqualTo(-65_537);
        assertThat(PingIds.STANDARD.id(size)).isEqualTo(Integer.MIN_VALUE);
        assertThat(PingIds.STANDARD.id(size + 1)).isEqualTo(-65_536);
    }

    @ParameterizedTest
    @FieldSource("IDS")
    void staysInItsRangeAndKnowsWhatItSent(PingIds ids) {
        assertThat(LongStream.rangeClosed(1, 200_000)
                        .allMatch(number -> ids.range().contains(ids.id(number))))
                .isTrue();
        assertThat(LongStream.rangeClosed(1, 31_000).allMatch(number -> ids.sentBy(number, ids.id(number))))
                .isTrue();
        assertThat(LongStream.rangeClosed(2, 31_000)
                        .filter(number -> ids.id(number) != ids.first())
                        .noneMatch(number -> ids.sentBy(number - 1, ids.id(number))))
                .isTrue();
    }

    @ParameterizedTest
    @FieldSource("IDS")
    void readsWhatItWrote(PingIds ids) {
        assertThat(PingIds.read(ids.text())).isEqualTo(ids);
        assertThat(PingIds.read(PingIds.STANDARD.text())).isEqualTo(PingIds.STANDARD);
    }
}
