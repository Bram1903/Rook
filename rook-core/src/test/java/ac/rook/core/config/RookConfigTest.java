/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config;

import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.config.Threshold;
import ac.rook.core.check.impl.packet.connection.KeepAliveLate;
import ac.rook.core.check.impl.packet.hands.slot.SlotAttack;
import ac.rook.core.check.impl.packet.hands.slot.SlotUse;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.punishment.PunishmentStep;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.config.section.MemorySection;
import ac.rook.core.recording.RecordingConfig;
import ac.rook.core.recording.save.SaveReason;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RookConfigTest {

    private static final CheckRegistry REGISTRY =
            new CheckRegistry(List.of(new RegisteredCheck(KeepAliveLate.INFO, KeepAliveLate::new)));

    private final RookConfig config = RookConfig.read(
            new MemorySection(Map.of(
                    "server-name", "lobby",
                    "recordings.everyone", "false",
                    "recordings.save", "flagged, noted",
                    "connection.timeout-seconds", "5",
                    "checks.punish", "false")),
            new MemorySection(Map.of(
                    "commands.kick", "kick %rk_player%",
                    "checks.packet.alert.at", "3",
                    "checks.keep-alive.mitigate", "false",
                    "checks.keep-alive.punish.at", "10",
                    "checks.keep-alive.punish.run", "kick")),
            new MemorySection(Map.of("command.reload.done", "Done")),
            new MemorySection(Map.of()),
            REGISTRY);

    @Test
    void readsEachFileInMemoryAsFromYaml() {
        assertThat(config.check(0))
                .isEqualTo(new CheckConfig(
                        true,
                        false,
                        true,
                        3,
                        new Threshold(3, 10),
                        true,
                        List.of(new PunishmentStep(new Threshold(10, 0), "kick")),
                        true));
        assertThat(config.commands())
                .containsEntry("kick", new PunishmentCommand(PunishmentType.KICK, "kick %rk_player%"));
        assertThat(config.alerts().server()).isEqualTo("lobby");
        assertThat(config.recordings())
                .isEqualTo(new RecordingConfig(
                        false, true, List.of(SaveReason.FLAGGED, SaveReason.NOTED), 14, 4096, 8192, 8));
        assertThat(config.connection().timeoutSeconds()).isEqualTo(5);
        assertThat(config.messages().command().reload().done().text()).isEqualTo("Done");
    }

    @Test
    void writesTheSettingsADecisionReadsWithACommandByItsNameAlone() {
        assertThat(config.settings(REGISTRY).sequencedEntrySet())
                .containsExactly(
                        Map.entry("checks.keep-alive.lasting-mitigations-at", "3"),
                        Map.entry("checks.keep-alive.enabled", "true"),
                        Map.entry("checks.keep-alive.mitigate", "false"),
                        Map.entry("checks.keep-alive.lasting-mitigations", "true"),
                        Map.entry("checks.keep-alive.alert.at", "3"),
                        Map.entry("checks.keep-alive.alert.every", "10"),
                        Map.entry("checks.keep-alive.alert.apart", "true"),
                        Map.entry("checks.keep-alive.punish.at", "10"),
                        Map.entry("checks.keep-alive.punish.every", "0"),
                        Map.entry("checks.keep-alive.punish.run", "kick"),
                        Map.entry("checks.keep-alive.punish.apart", "true"),
                        Map.entry("checks.mitigate", "true"),
                        Map.entry("checks.lasting-mitigations", "true"),
                        Map.entry("checks.punish", "false"),
                        Map.entry("checks.decay-minutes", "5"),
                        Map.entry("checks.rejoin-minutes", "30"),
                        Map.entry("checks.max-flags", "300"),
                        Map.entry("recordings.everyone", "false"),
                        Map.entry("recordings.chat", "true"),
                        Map.entry("recordings.save", "flagged, noted"),
                        Map.entry("recordings.delete-after-days", "14"),
                        Map.entry("recordings.max-size-mb", "4096"),
                        Map.entry("recordings.max-open-size-mb", "8192"),
                        Map.entry("recordings.max-replays", "8"),
                        Map.entry("connection.mitigate", "true"),
                        Map.entry("connection.pause-outbound", "true"),
                        Map.entry("connection.disconnect-out-of-order", "true"),
                        Map.entry("connection.allow-unsupported-clients", "false"),
                        Map.entry("connection.max-ping-millis", "500"),
                        Map.entry("connection.max-extra-reach", "1.0"),
                        Map.entry("connection.max-blink-ticks", "10"),
                        Map.entry("connection.pong-timeout-seconds", "10"),
                        Map.entry("connection.timeout-seconds", "5"),
                        Map.entry("clicks.enabled", "true"),
                        Map.entry("clicks.left-cps", "40"),
                        Map.entry("clicks.left-per-tick", "6"),
                        Map.entry("clicks.right-cps", "40"),
                        Map.entry("clicks.right-per-tick", "6"),
                        Map.entry("movement.simulation", "strict"),
                        Map.entry("movement.simulate-flying", "true"),
                        Map.entry("movement.prevent-no-slow", "true"),
                        Map.entry("movement.prevent-ghost-climbing", "true"),
                        Map.entry("movement.prevent-no-push", "false"));
    }

    @Test
    void readsTheSettingsItWroteBackOverTheDefaults() {
        RookConfig replayed =
                RookConfig.defaults(REGISTRY).withSettings(new MemorySection(config.settings(REGISTRY)), REGISTRY);

        assertThat(replayed.checks()).isEqualTo(config.checks());
        assertThat(replayed.violations()).isEqualTo(config.violations());
        assertThat(replayed.recordings()).isEqualTo(config.recordings());
        assertThat(replayed.connection()).isEqualTo(config.connection());
        assertThat(replayed.clicks()).isEqualTo(config.clicks());
        assertThat(replayed.simulation()).isEqualTo(config.simulation());
        assertThat(replayed.commands()).isEqualTo(RookConfig.defaults(REGISTRY).commands());
        assertThat(replayed.alerts()).isEqualTo(RookConfig.defaults(REGISTRY).alerts());
    }

    @Test
    void leavesWhatANoteLacksAsItStood() {
        RookConfig reloaded =
                config.withSettings(new MemorySection(Map.of("connection.timeout-seconds", "9")), REGISTRY);

        assertThat(reloaded.connection().timeoutSeconds()).isEqualTo(9);
        assertThat(reloaded.checks()).isEqualTo(config.checks());
        assertThat(reloaded.recordings()).isEqualTo(config.recordings());
    }

    @Test
    void aTypeTakesEverySettingOfItsFamilyItDoesNotSet() {
        CheckRegistry slots = new CheckRegistry(List.of(
                new RegisteredCheck(SlotAttack.INFO, SlotAttack::new),
                new RegisteredCheck(SlotUse.INFO, SlotUse::new)));
        RookConfig read = RookConfig.read(
                new MemorySection(Map.of()),
                new MemorySection(Map.of(
                        "commands.kick", "kick %rk_player%",
                        "checks.slot.punish.at", "10",
                        "checks.slot.punish.run", "kick",
                        "checks.slot.types.attack.punish.at", "3")),
                new MemorySection(Map.of()),
                new MemorySection(Map.of()),
                slots);

        assertThat(read.check(0).punish()).containsExactly(new PunishmentStep(new Threshold(3, 0), "kick"));
        assertThat(read.check(1).punish()).containsExactly(new PunishmentStep(new Threshold(10, 0), "kick"));
        assertThat(read.settings(slots)).containsEntry("checks.slot.types.attack.punish.at", "3");
    }

    @Test
    void aListOfStepsReplacesTheCategorysAndIsReadBackFromItsSettings() {
        RookConfig read = RookConfig.of(
                REGISTRY,
                Map.of(
                        "commands.kick", "kick %rk_player%",
                        "checks.packet.punish.at", "5",
                        "checks.packet.punish.every", "1",
                        "checks.packet.punish.run", "kick",
                        "checks.keep-alive.punish.1.at", "10",
                        "checks.keep-alive.punish.1.run", "kick",
                        "checks.keep-alive.punish.2.at", "20",
                        "checks.keep-alive.punish.2.every", "2",
                        "checks.keep-alive.punish.2.run", "kick"));

        assertThat(read.check(0).punish())
                .containsExactly(
                        new PunishmentStep(new Threshold(10, 0), "kick"),
                        new PunishmentStep(new Threshold(20, 2), "kick"));
        assertThat(RookConfig.defaults(REGISTRY)
                        .withSettings(new MemorySection(read.settings(REGISTRY)), REGISTRY)
                        .checks())
                .isEqualTo(read.checks());
    }
}
