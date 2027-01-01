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

class MemorySectionTest {

    private final ConfigSection section = new MemorySection(Map.of(
            "recordings.everyone", "false",
            "recordings.save", "flagged, noted",
            "recordings.delete-after-days", "3",
            "latency.timeout", "-1",
            "commands.kick", "kick %rk_player%",
            "commands.staff.ban", "ban %rk_player%",
            "server", "lobby"));

    @Test
    void readsEachTypeBelowAChildSectionByItsWholeKey() {
        ConfigSection recordings = section.section("recordings");

        assertThat(recordings.bool("everyone", true)).isFalse();
        assertThat(recordings.list("save", "reasons", List.of())).containsExactly("flagged", "noted");
        assertThat(recordings.number("delete-after-days", 14)).isEqualTo(3);
        assertThat(section.text("server", "server")).isEqualTo("lobby");
    }

    @Test
    void takesTheDefaultForAKeyItLacksOrAValueOfTheWrongType() {
        assertThat(section.section("recordings").number("max-size-mb", 4096)).isEqualTo(4096);
        assertThat(section.section("latency").number("timeout", 30)).isEqualTo(30);
        assertThat(section.bool("server", true)).isTrue();
        assertThat(section.section("alerts").list("save", "reasons", List.of("always")))
                .containsExactly("always");
    }

    @Test
    void givesEveryTextBelowASectionByItsKeyThere() {
        assertThat(section.section("commands").texts())
                .isEqualTo(Map.of("kick", "kick %rk_player%", "staff.ban", "ban %rk_player%"));
    }
}
