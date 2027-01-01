/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.api.mitigation.RookMitigationRequest;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class AlertsCommandsTest {

    @TempDir
    Path folder;

    private StandardCommands commands;
    private TestSender viewer;

    @BeforeEach
    void start() {
        commands = new StandardCommands(folder);
        viewer = commands.tester().server().join("Viewer", "rook.command.alerts");
    }

    @AfterEach
    void close() {
        commands.close();
    }

    @Test
    void alertsSwitchesOffThenOn() {
        commands.tester().run(viewer, "rook alerts");
        assertThat(commands.viewers().checks().on(viewer.uniqueId())).isFalse();
        commands.tester().run(viewer, "rook alerts");

        assertThat(commands.viewers().checks().on(viewer.uniqueId())).isTrue();
        assertThat(viewer.messages()).containsExactly("♜ Rook » Alerts disabled", "♜ Rook » Alerts enabled");
    }

    @Test
    void testSwitchesTestAlertsOnThenOffAndLeavesTheAlertsAsTheyWere() {
        TestSender tester = commands.tester().server().join("Tester", "rook.command.test");

        commands.tester().run(tester, "rook test");
        assertThat(commands.viewers().tests().on(tester.uniqueId())).isTrue();
        commands.tester().run(tester, "rook test");

        assertThat(commands.viewers().tests().on(tester.uniqueId())).isFalse();
        assertThat(commands.viewers().checks().on(tester.uniqueId())).isTrue();
        assertThat(tester.messages())
                .containsExactly(
                        "♜ Rook » Test alerts enabled",
                        "Your own flags are now shown right away",
                        "♜ Rook » Test alerts disabled",
                        "Your own flags are shown as normal alerts again");
    }

    @Test
    void verboseSwitchesOnThenOff() {
        TestSender staff = commands.tester().server().join("Staff", "rook.command.verbose");

        commands.tester().run(staff, "rook verbose");
        assertThat(commands.viewers().verbose().on(staff.uniqueId())).isTrue();
        commands.tester().run(staff, "rook verbose");

        assertThat(commands.viewers().verbose().on(staff.uniqueId())).isFalse();
        assertThat(staff.messages()).containsExactly("♜ Rook » Verbose enabled", "♜ Rook » Verbose disabled");
    }

    @Test
    void connectionSwitchesConnectionAlertsOnThenOff() {
        TestSender staff = commands.tester().server().join("Staff", "rook.command.connection");

        commands.tester().run(staff, "rook connection");
        assertThat(commands.viewers().connections().on(staff.uniqueId())).isTrue();
        commands.tester().run(staff, "rook connection");

        assertThat(commands.viewers().connections().on(staff.uniqueId())).isFalse();
        assertThat(staff.messages())
                .containsExactly("♜ Rook » Connection alerts enabled", "♜ Rook » Connection alerts disabled");
    }

    @Test
    void mitigationsSwitchesMitigationAlertsAndShowsThoseOfAPlayer() {
        TestSender staff = commands.tester().server().join("Staff", "rook.command.mitigations");
        commands.tester().server().join("Steve");

        commands.tester().run(staff, "rook mitigations");
        assertThat(commands.viewers().mitigations().on(staff.uniqueId())).isTrue();
        assertThat(commands.viewers().connections().on(staff.uniqueId())).isFalse();
        commands.tester().run(staff, "rook mitigations");
        commands.tester().run(staff, "rook mitigations show Steve");

        assertThat(commands.viewers().mitigations().on(staff.uniqueId())).isFalse();
        assertThat(staff.messages())
                .containsExactly(
                        "♜ Rook » Mitigation alerts enabled",
                        "♜ Rook » Mitigation alerts disabled",
                        "♜ Rook » Steve has no active mitigations");
    }

    @Test
    void focusShowsOnePlayersAlerts() {
        TestSender steve = commands.tester().server().join("Steve");

        commands.tester().run(viewer, "rook alerts focus steve");

        assertThat(commands.viewers().focus(viewer.uniqueId())).contains(steve.uniqueId());
        assertThat(viewer.messages()).containsExactly("♜ Rook » Only showing alerts for Steve");
    }

    @Test
    void focusOnAPlayerWhoIsNotOnlineChangesNothing() {
        assertThat(commands.tester().run(viewer, "rook alerts focus Ghost")).isZero();

        assertThat(commands.viewers().checks().on(viewer.uniqueId())).isTrue();
        assertThat(viewer.messages()).containsExactly("♜ Rook » Ghost is not online");
    }

    @Test
    void activeMitigationsAreShownWithTheirSourceAndTimeLeft() {
        ApiSession session = new ApiSession();
        session.join();
        CommandTester tester = new CommandTester(
                CommandRegistry.of(AlertCommands.of(session.config(), session.viewers(), session.users())),
                session.config());
        tester.server().join(TestSender.player("Steve", ApiSession.PLAYER));
        TestSender console = TestSender.console("rook.command.mitigations");
        session.user()
                .mitigations()
                .start(
                        new TestPlugin("Duels").plugin(),
                        RookMitigationRequest.scaled(RookMitigationType.ATTACK_DAMAGE, 0.75)
                                .lasting(Duration.ofSeconds(15)));

        tester.run(console, "rook mitigations show Steve");

        assertThat(console.messages()).containsExactly("♜ Rook » Damage lowered for 15s (Duels)");
    }
}
