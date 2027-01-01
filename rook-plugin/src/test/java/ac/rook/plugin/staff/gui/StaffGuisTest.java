/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui;

import ac.rook.api.exemption.RookExemptionRequest;
import ac.rook.api.exemption.RookExemptionScope;
import ac.rook.api.exemption.RookExemptionType;
import ac.rook.api.mitigation.RookMitigationRequest;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.command.TestServer;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.update.AvailableUpdate;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class StaffGuisTest {

    private static final int SUBJECT = 4;
    private static final int FIRST = 10;
    private static final int PLAYERS = 19;
    private static final int FIND = 21;
    private static final int MIDDLE = 22;
    private static final int ALERTS = 36;
    private static final int MITIGATION_ALERTS = 40;
    private static final int CONNECTIONS = 42;
    private static final int CHECKS = 19;
    private static final int MODS = 21;
    private static final int EXEMPTIONS = 23;
    private static final int MITIGATIONS = 25;
    private static final int RECORD = 41;
    private static final int FILTER = 45;
    private static final int ORDER = 53;

    private final ApiSession session = new ApiSession();
    private final TestSender staff = TestSender.player(
            "Staff",
            "rook.command.gui",
            "rook.gui.players",
            "rook.command.alerts",
            "rook.command.mitigations",
            "rook.command.connection");
    private final GuiTester tester = new GuiTester(session.config(), staff);
    private final TestGuiWindow shown = tester.shown();
    private final RookGuis guis = new RookGuis(
            session.users(),
            session.viewers(),
            null,
            null,
            new AvailableUpdate(),
            new TestServer().server(),
            session::nanos);

    @BeforeEach
    void join() {
        session.join();
        session.sendBrand("fab§cric<red>");
        session.advanceTo(Duration.ofMinutes(65).toNanos());
        session.tickEnd();
    }

    @Test
    void homeShowsWhoFlaggedMostAndSwitchesTheViewersAlerts() {
        tester.open(guis.home(staff.player()));

        assertThat(shown.lore(SUBJECT)).contains("Server: Paper 1.21.11").doesNotContain("");
        assertThat(shown.lore(PLAYERS)).containsExactly("Online: 1", "", "1. Steve ×1", "", "» Click to open");
        assertThat(shown.name(ALERTS)).isEqualTo("Alerts: On");
        assertThat(shown.name(CONNECTIONS)).isEqualTo("Connection alerts: Off");

        tester.click(ALERTS, ClickType.LEFT);
        tester.click(MITIGATION_ALERTS, ClickType.LEFT);
        tester.click(CONNECTIONS, ClickType.LEFT);

        assertThat(shown.name(ALERTS)).isEqualTo("Alerts: Off");
        assertThat(shown.name(MITIGATION_ALERTS)).isEqualTo("Mitigation alerts: On");
        assertThat(shown.name(CONNECTIONS)).isEqualTo("Connection alerts: On");
        assertThat(session.viewers().checks().on(staff.uniqueId())).isFalse();
        assertThat(session.viewers().connections().on(staff.uniqueId())).isTrue();
    }

    @Test
    void playersShowsEachPlayerWithWhatTheClientNamedItselfAsText() {
        tester.open(guis.home(staff.player()));
        tester.click(PLAYERS, ClickType.LEFT);

        assertThat(shown.title()).isEqualTo("Players online");
        assertThat(shown.name(FIRST)).isEqualTo("#1 Steve");
        assertThat(shown.lore(FIRST))
                .containsExactly(
                        "Violation level: 1",
                        "Checks: Cheat 1",
                        "Flags this session: 1",
                        "",
                        "Client version: " + session.user().clientVersion().name(),
                        "Brand: fabcric<red>",
                        "Online for: 1h5m",
                        "",
                        "» Click to open");

        tester.click(FILTER, ClickType.LEFT);
        tester.click(ORDER, ClickType.LEFT);

        assertThat(shown.lore(FILTER)).startsWith("- all players", "» flagged players");
        assertThat(shown.lore(ORDER)).startsWith("- violation level", "» name", "- latency");
        assertThat(shown.name(FIRST)).isEqualTo("#1 Steve");
    }

    @Test
    void aTypedNameShowsThePlayersWithItAndGoesBackHome() {
        tester.open(guis.home(staff.player()));

        tester.click(FIND, ClickType.LEFT);
        tester.chat("alex");
        assertThat(shown.name(MIDDLE)).isEqualTo("No players found");

        tester.click(0, ClickType.LEFT);
        tester.click(FIND, ClickType.LEFT);
        tester.chat("STE");
        assertThat(shown.name(FIRST)).isEqualTo("#1 Steve");
    }

    @Test
    void aWholeNameAndAClickOnAPlayerOpenTheProfile() {
        session.user()
                .mitigations()
                .start(
                        session.rook().plugin(),
                        RookMitigationRequest.of(RookMitigationType.GLIDE).lasting(Duration.ofSeconds(30)));
        session.user()
                .exemptions()
                .start(
                        session.rook().plugin(),
                        RookExemptionRequest.of(RookExemptionScope.everyCheck())
                                .types(RookExemptionType.ALERT)
                                .reason("Arena <red>"));
        tester.open(guis.home(staff.player()));
        tester.click(FIND, ClickType.LEFT);
        tester.chat("steve");

        assertThat(shown.title()).isEqualTo("Steve");
        assertThat(shown.lore(SUBJECT)).startsWith("Violation level: 1", "Checks: Cheat 1", "Flags this session: 1");
        assertThat(shown.lore(CHECKS)).containsExactly("Cheat 1");
        assertThat(shown.lore(MODS)).containsExactly("No known mods found");
        assertThat(shown.lore(EXEMPTIONS)).containsExactly("Arena <red> permanent");
        assertThat(shown.lore(MITIGATIONS)).contains("Gliding blocked 30s");
        assertThat(shown.name(RECORD)).isEqualTo("Record");
        assertThat(shown.lore(RECORD)).containsExactly("No permission");

        tester.click(0, ClickType.LEFT);
        tester.click(PLAYERS, ClickType.LEFT);
        tester.click(FIRST, ClickType.LEFT);
        assertThat(shown.title()).isEqualTo("Steve");
    }

    @Test
    void theProfileOfAPlayerNotOnlineShowsOffline() {
        tester.open(guis.profile("Alex"));

        assertThat(shown.title()).isEqualTo("Alex");
        assertThat(shown.lore(SUBJECT)).startsWith("Not online");
    }

    @Test
    void whatAViewerMayNotDoIsLocked() {
        TestSender helper = TestSender.player("Helper", "rook.command.gui");
        GuiTester locked = new GuiTester(session.config(), helper);
        locked.open(guis.home(helper.player()));

        assertThat(locked.shown().lore(PLAYERS)).containsExactly("No permission");
        assertThat(locked.shown().lore(ALERTS)).containsExactly("No permission");
        locked.click(PLAYERS, ClickType.LEFT);
        assertThat(locked.shown().title()).isEqualTo("♜ Rook");
    }
}
