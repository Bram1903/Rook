/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.punishment;

import ac.rook.core.config.section.MemorySection;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PunishmentCommandTest {

    @Test
    void itsNameOrAMarkInFrontOfItSaysWhatACommandDoes() {
        Map<String, PunishmentCommand> commands = PunishmentCommand.readAll(new MemorySection(Map.of(
                "ban", "ban %rk_player%",
                "Kick", "[ban] kick %rk_player%",
                "month", "[ban] tempban %rk_player% 30d",
                "notify", "notify %rk_player%",
                "mute", "[unknown] mute %rk_player%")));

        assertThat(commands)
                .contains(
                        Map.entry("ban", new PunishmentCommand(PunishmentType.BAN, "ban %rk_player%")),
                        Map.entry("Kick", new PunishmentCommand(PunishmentType.BAN, "kick %rk_player%")),
                        Map.entry("month", new PunishmentCommand(PunishmentType.BAN, "tempban %rk_player% 30d")),
                        Map.entry("notify", new PunishmentCommand(PunishmentType.COMMAND, "notify %rk_player%")),
                        Map.entry("mute", new PunishmentCommand(PunishmentType.COMMAND, "mute %rk_player%")));
    }

    @Test
    void banIsTheFirstOfItsTypeWhereNoneHasThatName() {
        PunishmentCommand own = new PunishmentCommand(PunishmentType.BAN, "tempban %rk_player% 30d");
        assertThat(PunishmentCommand.readAll(new MemorySection(Map.of("month", "[ban] tempban %rk_player% 30d"))))
                .containsEntry("month", own)
                .containsEntry("ban", own);
    }

    @Test
    void kickAndBanAreThereWhereChecksYmlHasNone() {
        assertThat(PunishmentCommand.readAll(new MemorySection(Map.of("ban", "tempban %rk_player% 30d"))))
                .containsOnly(
                        Map.entry("ban", new PunishmentCommand(PunishmentType.BAN, "tempban %rk_player% 30d")),
                        Map.entry(
                                "kick",
                                new PunishmentCommand(PunishmentType.KICK, "kick %rk_player% Unfair advantage")));
    }
}
