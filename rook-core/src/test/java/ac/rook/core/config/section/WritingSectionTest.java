/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.section;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WritingSectionTest {

    @Test
    void writesDownEachValueReadByItsWholeKeyInTheOrderRead() {
        WritingSection written = new WritingSection();
        ConfigSection recordings = written.section("recordings");

        assertThat(recordings.bool("everyone", true)).isTrue();
        assertThat(recordings.list("save", "reasons", List.of("punished", "labelled")))
                .containsExactly("punished", "labelled");
        assertThat(written.section("latency").number("timeout", 30)).isEqualTo(30);
        assertThat(written.text("server", "lobby")).isEqualTo("lobby");

        assertThat(written.written().sequencedEntrySet())
                .containsExactly(
                        Map.entry("recordings.everyone", "true"),
                        Map.entry("recordings.save", "punished, labelled"),
                        Map.entry("latency.timeout", "30"),
                        Map.entry("server", "lobby"));
    }

    @Test
    void aSectionThatIsWrittenHasNoTexts() {
        assertThat(new WritingSection().section("commands").texts()).isEmpty();
    }
}
