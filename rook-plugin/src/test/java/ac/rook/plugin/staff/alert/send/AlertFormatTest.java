/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.core.alert.Alert;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.impl.packet.connection.KeepAliveLate;
import ac.rook.core.check.impl.timer.TimerFast;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.TypeFlags;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AlertFormatTest {

    private static final UUID PLAYER = new UUID(0, 1);
    private static final String FAST_DETAILS = "3 ticks faster than expected in 2.0 seconds";

    private final AlertFormat format = new AlertFormat(new ConfigHolder(RookConfig.defaults(CheckRegistry.standard())));

    @Test
    void theLineShowsTheChecksNameAloneWithTheReasonAndTheCountOnlyWhereTheAlertHasThem() {
        assertThat(line(transactionOrder(1, 1))).isEqualTo("♜ Rook » DevBram failed Keep Alive VL[1]");
        assertThat(line(transactionOrder(4, 2))).isEqualTo("♜ Rook » DevBram failed Keep Alive VL[4] ×2");
        assertThat(line(timer(3, 1))).isEqualTo("♜ Rook » DevBram failed Timer (Fast) VL[3]");
        assertThat(line(timer(3, 3))).isEqualTo("♜ Rook » DevBram failed Timer (Fast) VL[3] ×3");
    }

    @Test
    void theHoverShowsWhatHappenedAndTheClientAndAClickCopiesTheName() {
        Component chat = format.chat(Snapshots.of(timer(3, 3)));

        assertThat(hover(chat))
                .containsExactly(
                        TimerFast.INFO.description(),
                        "Details: " + FAST_DETAILS,
                        "",
                        "Version: 1.21.11",
                        "Ping: 45 ms",
                        "CPS: 7 left, 3 right",
                        "",
                        "Click to copy DevBram");
        assertThat(chat.clickEvent()).isEqualTo(ClickEvent.copyToClipboard("DevBram"));
    }

    @Test
    void theHoverLeavesOutTheDetailWhereTheCheckWroteNone() {
        assertThat(hover(format.chat(Snapshots.of(transactionOrder(1, 1)))))
                .contains(KeepAliveLate.INFO.description())
                .noneMatch(line -> line.startsWith("Details"));
    }

    @Test
    void theConsoleGetsTheLineAsPlainTextWithTheDetailsAfterIt() {
        assertThat(format.console(Snapshots.of(timer(3, 3))))
                .isEqualTo("♜ Rook » DevBram failed Timer (Fast) VL[3] ×3: " + FAST_DETAILS);
        assertThat(format.console(Snapshots.of(transactionOrder(1, 1))))
                .isEqualTo("♜ Rook » DevBram failed Keep Alive VL[1]");
    }

    @Test
    void aConnectionAlertShowsWhatWasCancelledAndThatItIsNoViolation() {
        Alert alert = compensation(45, 3);

        assertThat(line(alert)).isEqualTo("♜ Rook » DevBram Lag Compensation [Hit cancelled] ×3");
        assertThat(line(compensation(45, 1))).isEqualTo("♜ Rook » DevBram Lag Compensation [Hit cancelled]");
        assertThat(hover(format.chat(Snapshots.of(alert))))
                .containsExactly(
                        Limit.LAG_COMPENSATION.description(),
                        "Details: 0.42 blocks out of reach with 640 ms latency",
                        "This is not a violation",
                        "",
                        "Version: 1.21.11",
                        "Ping: 45 ms",
                        "CPS: 7 left, 3 right",
                        "",
                        "Click to copy DevBram");
        assertThat(format.console(Snapshots.of(alert)))
                .isEqualTo(
                        "♜ Rook » DevBram Lag Compensation [Hit cancelled] ×3: 0.42 blocks out of reach with 640 ms latency");
    }

    @Test
    void theHoverOfAConnectionAlertLeavesOutAPingNotMeasuredYet() {
        assertThat(hover(format.chat(Snapshots.of(compensation(PlayerStats.UNMEASURED, 1)))))
                .noneMatch(line -> line.startsWith("Ping"));
    }

    @Test
    void theHoverShowsTheClicksOnlyOfAPlayerWhoClicks() {
        assertThat(hover(format.chat(Snapshots.of(compensation(new PlayerStats(45, 0, 0), 1)))))
                .noneMatch(line -> line.startsWith("CPS"));
    }

    private static ConnectionAlert compensation(int ping, int count) {
        return compensation(new PlayerStats(ping, 7, 3), count);
    }

    private static ConnectionAlert compensation(PlayerStats stats, int count) {
        AppliedLimit applied = new AppliedLimit(
                PLAYER,
                "DevBram",
                "1.21.11",
                stats,
                Limit.LAG_COMPENSATION,
                LimitAction.ATTACK,
                "0.42 blocks out of reach with 640 ms latency");
        return new ConnectionAlert("lobby", applied, count);
    }

    private String line(Alert alert) {
        return plain(format.chat(Snapshots.of(alert)));
    }

    private static String[] hover(Component chat) {
        assertThat(chat.hoverEvent()).isNotNull();
        return plain((Component) chat.hoverEvent().value()).split("\n", -1);
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static CheckAlert timer(int level, int flags) {
        return new CheckAlert(
                "lobby",
                PLAYER,
                "DevBram",
                "1.21.11",
                new PlayerStats(45, 7, 3),
                TimerFast.INFO.name(),
                TimerFast.INFO.category().displayName(),
                TimerFast.INFO.description(),
                "",
                level,
                12,
                flags,
                FAST_DETAILS,
                group(TimerFast.INFO, level, flags),
                true);
    }

    private static CheckAlert transactionOrder(int level, int flags) {
        CheckInfo info = KeepAliveLate.INFO;
        return new CheckAlert(
                "lobby",
                PLAYER,
                "DevBram",
                "1.21.11",
                new PlayerStats(45, 7, 3),
                info.name(),
                info.category().displayName(),
                info.description(),
                "",
                level,
                12,
                flags,
                "",
                group(info, level, flags),
                false);
    }

    private static FlagGroup group(CheckInfo check, int level, int flags) {
        return new FlagGroup(
                check.family(), check.defaults().alertsAsFamily(), level, 12, List.of(new TypeFlags(check, flags)));
    }
}
