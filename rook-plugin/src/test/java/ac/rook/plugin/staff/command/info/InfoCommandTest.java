/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.info;

import ac.rook.api.mitigation.RookMitigationRequest;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class InfoCommandTest {

    private static final long MILLISECOND = 1_000_000L;

    private final ApiSession session = new ApiSession();
    private final TestPlugin duels = new TestPlugin("Duels");
    private final CommandTester tester = new CommandTester(
            CommandRegistry.of(InfoCommands.of(session.config(), null, session.users())), session.config());
    private final TestSender console = TestSender.console("rook.command.info");

    @BeforeEach
    void join() {
        session.join();
        tester.server().join(TestSender.player("Steve", ApiSession.PLAYER));
    }

    @Test
    void aPlayerWhoJustJoinedHasOnlyAFewLines() {
        assertThat(info()).isEqualTo("""
                ♜ Rook » Information about Steve
                Version: 26.4
                Sensitivity: not measured yet
                Flags since they joined: 0
                No active mitigations""");
    }

    @Test
    void theClientItsModsAndMitigationsAreOneMessage() {
        session.sendBrand("fabric");
        session.sendChannel("freecam:main");
        playTicks(100, 26);

        assertThat(info()).isEqualTo("""
                ♜ Rook » Information about Steve
                Version: 26.4
                Client: fabric
                Mods: Freecam
                Ping: 26ms
                Sensitivity: not measured yet
                Flags since they joined: 100
                Active mitigations:
                - Attacks blocked [Cheat] 1s left""");
    }

    @ParameterizedTest
    @CsvSource({"0.5, 100", "0.493, 98", "0.8, 160"})
    void theSensitivityIsShownAsInTheGame(double sensitivity, int percent) {
        session.serverTick();
        session.sendPongs();
        session.moveMouse(sensitivity);
        session.moveMouse(sensitivity);

        assertThat(info()).contains("\nSensitivity: " + percent + "%\n");
    }

    @Test
    void aMitigationHasItsFactorItsSourceAndItsTimeLeft() {
        session.tickEnd();
        start(RookMitigationRequest.scaled(RookMitigationType.ATTACK_DAMAGE, 0.75)
                .lasting(Duration.ofSeconds(15)));
        start(RookMitigationRequest.scaled(RookMitigationType.DEFENSE, 0.8).lasting(Duration.ofMillis(14_001)));
        start(RookMitigationRequest.of(RookMitigationType.ITEM_USE));

        assertThat(info().lines().skip(5))
                .containsExactlyInAnyOrder(
                        "- Attacks blocked [Cheat] 1s left",
                        "- Damage lowered 25% [Duels] 15s left",
                        "- Takes more damage 25% [Duels] 15s left",
                        "- Item use blocked [Duels] no end");
    }

    @Test
    void theBrandIsCutAndNeverParsed() {
        session.sendBrand("<red><rk_player>" + "x".repeat(100));

        assertThat(info()).contains("\nClient: <red><rk_player>" + "x".repeat(48) + "\n");
    }

    @Test
    void aPlayerWhoIsOfflineOrNotCheckedIsNamed() {
        tester.server().join("Bedrock");

        assertThat(tester.run(console, "rook info Alex")).isZero();
        assertThat(tester.run(console, "rook info Bedrock")).isZero();

        assertThat(console.messages())
                .containsExactly("♜ Rook » Alex is not online", "♜ Rook » Bedrock is not checked");
    }

    private void playTicks(int ticks, int ping) {
        for (int tick = 0; tick < ticks; tick++) {
            session.advanceTo(tick * 50 * MILLISECOND);
            session.serverTick();
            session.serverTickEnd();
            session.advanceTo((tick * 50 + ping) * MILLISECOND);
            session.sendPongs();
            session.tickEnd();
        }
    }

    private void start(RookMitigationRequest request) {
        session.user().mitigations().start(duels.plugin(), request).orElseThrow();
    }

    private String info() {
        assertThat(tester.run(console, "rook info Steve")).isEqualTo(1);
        assertThat(console.messages()).hasSize(1);
        return console.messages().getFirst();
    }
}
