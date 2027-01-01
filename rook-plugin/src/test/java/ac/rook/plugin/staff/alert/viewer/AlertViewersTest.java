/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.viewer;

import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.section.MemorySection;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AlertViewersTest {

    private static final UUID VIEWER = new UUID(0, 9);
    private static final UUID STEVE = new UUID(0, 1);
    private static final UUID ALEX = new UUID(0, 2);

    private final AlertViewers viewers =
            new AlertViewers(new ConfigHolder(RookConfig.defaults(CheckRegistry.standard())), ViewerListener.none());
    private final CheckAlert steve = alert(STEVE);
    private final CheckAlert alex = alert(ALEX);

    @Test
    void seesEveryPlayersAlertsByDefaultAndNoneOnceSwitchedOff() {
        assertThat(viewers.sees(VIEWER, steve)).isTrue();
        assertThat(viewers.sees(VIEWER, alex)).isTrue();

        viewers.toggleChecks(VIEWER);
        assertThat(viewers.sees(VIEWER, steve)).isFalse();

        viewers.toggleChecks(VIEWER);
        assertThat(viewers.sees(VIEWER, alex)).isTrue();
    }

    @Test
    void whoNeverChoseSeesNothingUntilSwitchedOnWhereAlertsAreOffAtJoin() {
        AlertViewers off = new AlertViewers(
                new ConfigHolder(RookConfig.read(
                        new MemorySection(Map.of("alerts.on-join", "false")),
                        new MemorySection(Map.of()),
                        new MemorySection(Map.of()),
                        new MemorySection(Map.of()),
                        CheckRegistry.standard())),
                ViewerListener.none());

        assertThat(off.sees(VIEWER, steve)).isFalse();
        off.toggleChecks(VIEWER);
        assertThat(off.sees(VIEWER, steve)).isTrue();
    }

    @Test
    void aFocusSeesOnePlayersAlertsUntilSwitchedOff() {
        viewers.focus(VIEWER, STEVE);
        viewers.verbose().set(VIEWER, true);

        assertThat(viewers.seesVerboseOf(VIEWER, STEVE)).isTrue();
        assertThat(viewers.seesVerboseOf(VIEWER, ALEX)).isFalse();

        assertThat(viewers.sees(VIEWER, steve)).isTrue();
        assertThat(viewers.sees(VIEWER, alex)).isFalse();
        viewers.toggleChecks(VIEWER);
        assertThat(viewers.sees(VIEWER, steve)).isFalse();
    }

    @Test
    void aTesterSeesTheOtherPlayersAlertsAsBeforeAndTheirFlagsInNoCombinedOne() {
        viewers.tests().set(VIEWER, true);

        assertThat(viewers.sees(VIEWER, steve)).isTrue();
        assertThat(viewers.sees(VIEWER, alert(VIEWER))).isFalse();
        assertThat(viewers.sees(ALEX, alert(VIEWER))).isTrue();

        viewers.tests().set(VIEWER, false);
        assertThat(viewers.sees(VIEWER, alert(VIEWER))).isTrue();
    }

    @Test
    void connectionAlertsAreShownOnlyToWhoSwitchedThemOnWhateverTheirChoiceOfAlerts() {
        ConnectionAlert connection = new ConnectionAlert(
                "lobby",
                new AppliedLimit(
                        STEVE, "Steve", "1.21.11", new PlayerStats(45, 7, 3), Limit.LAG_SPIKE, LimitAction.ATTACK, ""),
                1);
        assertThat(viewers.sees(VIEWER, connection)).isFalse();

        viewers.connections().set(VIEWER, true);
        viewers.checks().set(VIEWER, false);

        assertThat(viewers.sees(VIEWER, connection)).isTrue();
        assertThat(viewers.sees(VIEWER, steve)).isFalse();
    }

    private static CheckAlert alert(UUID player) {
        return new CheckAlert(
                "lobby",
                player,
                "Steve",
                "1.21.11",
                new PlayerStats(45, 7, 3),
                "Keep Alive",
                "Packet",
                "",
                "",
                1,
                1,
                1,
                "",
                FlagGroup.named("Keep Alive"),
                true);
    }
}
