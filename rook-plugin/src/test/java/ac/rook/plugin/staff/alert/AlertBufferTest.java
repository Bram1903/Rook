/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert;

import ac.rook.core.alert.Alert;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.plugin.staff.alert.combine.IntervalBuffer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AlertBufferTest {

    private static final AlertSource SOURCE = new AlertSource.Applied(null);
    private static final UUID STEVE = new UUID(0, 1);
    private static final UUID ALEX = new UUID(0, 2);

    private final List<Alert> sent = new ArrayList<>();
    private final List<Runnable> waiting = new ArrayList<>();
    private final List<Integer> delays = new ArrayList<>();
    private final IntervalBuffer<QueuedAlert> buffer = new IntervalBuffer<>(
            (before, latest) -> latest.after(before), sending -> sent.add(sending.alert()), (task, millis) -> {
                waiting.add(task);
                delays.add(millis);
            });

    private int intervalMillis = 10_000;

    @Test
    void combinesTheAlertsOfOneCheckOnOnePlayerIntoOneWithTheLevelReachedAndTheFlagsItAddsUp() {
        add(alert(STEVE, "packet.a", 1, "first"));
        add(alert(STEVE, "packet.a", 2, "second"));
        add(alert(STEVE, "packet.b", 1, "other check"));
        add(alert(ALEX, "packet.a", 1, "other player"));
        add(alert(STEVE, "packet.a", 3, "third"));
        assertThat(sent).isEmpty();
        assertThat(delays).containsExactly(1000, 1000, 1000);

        runWaiting();

        assertThat(checks())
                .extracting(alert -> alert.player() + " " + alert.category() + "." + alert.check() + " " + alert.level()
                        + " x" + alert.count() + " " + alert.details())
                .containsExactly(
                        "Steve packet.a 3 x3 third",
                        "Steve packet.b 1 x1 other check",
                        "Alex packet.a 1 x1 other player");
    }

    @Test
    void sendsWhatIsPendingForAPlayerWhoLeavesAtOnce() {
        add(alert(STEVE, "packet.a", 1, ""));
        add(alert(ALEX, "packet.a", 1, ""));

        buffer.flush(pending -> pending.alert().uniqueId().equals(STEVE));
        assertThat(sent).extracting(Alert::player).containsExactly("Steve");

        runWaiting();
        assertThat(sent).extracting(Alert::player).containsExactly("Steve", "Alex");
    }

    @Test
    void combinesNoAlertsOfOneCheckWithDifferentReasons() {
        add(alert(STEVE, "packet.a", "Fast", 1));
        add(alert(STEVE, "packet.a", "Slow", 2));
        add(alert(STEVE, "packet.a", "Fast", 3));
        runWaiting();

        assertThat(checks())
                .extracting(alert -> alert.reason() + " " + alert.level() + " x" + alert.count())
                .containsExactly("Fast 3 x2", "Slow 2 x1");
    }

    @Test
    void sendsEachAlertAloneWhereNothingIsCombined() {
        intervalMillis = 0;
        add(alert(STEVE, "packet.a", 1, ""));
        add(alert(STEVE, "packet.a", 2, ""));
        runWaiting();

        assertThat(delays).containsExactly(0, 0);
        assertThat(sent).extracting(Alert::count).containsExactly(1, 1);
    }

    @Test
    void combinesWhatOneLimitTookFromOnePlayerApartFromWhatElseItTook() {
        add(limited(Limit.LAG_SPIKE, LimitAction.ATTACK, "no response for 3000 ms"));
        add(limited(Limit.LAG_SPIKE, LimitAction.SETBACK, "no response for 3010 ms"));
        add(limited(Limit.LAG_SPIKE, LimitAction.ATTACK, "no response for 3200 ms"));
        add(alert(STEVE, "packet.a", 1, ""));
        runWaiting();

        assertThat(sent)
                .extracting(alert -> alert.details() + " x" + alert.count())
                .containsExactly("no response for 3200 ms x2", "no response for 3010 ms x1", " x1");
    }

    @Test
    void sendsTheFirstWithinASecondAndWhatFollowsCombinedOnceAnInterval() {
        add(alert(STEVE, "packet.a", 1, ""));
        runWaiting();
        assertThat(sent).hasSize(1);

        add(alert(STEVE, "packet.a", 2, ""));
        add(alert(STEVE, "packet.a", 3, ""));
        assertThat(sent).hasSize(1);
        assertThat(delays).containsExactly(1000, 10_000);

        runWaiting();
        assertThat(checks())
                .extracting(alert -> alert.level() + " x" + alert.count())
                .containsExactly("1 x1", "3 x2");

        runWaiting();
        add(alert(STEVE, "packet.a", 4, ""));
        assertThat(delays).containsExactly(1000, 10_000, 10_000, 1000);
    }

    private void runWaiting() {
        List<Runnable> due = List.copyOf(waiting);
        waiting.clear();
        due.forEach(Runnable::run);
    }

    private void add(Alert alert) {
        buffer.add(alert.combineKey(), new QueuedAlert(alert, SOURCE), intervalMillis);
    }

    private List<CheckAlert> checks() {
        return sent.stream().map(CheckAlert.class::cast).toList();
    }

    private static ConnectionAlert limited(Limit limit, LimitAction action, String detail) {
        return new ConnectionAlert(
                "lobby",
                new AppliedLimit(STEVE, "Steve", "1.21.11", new PlayerStats(45, 7, 3), limit, action, detail),
                1);
    }

    private static CheckAlert alert(UUID player, String check, int level, String details) {
        return alert(player, check, "", level, details);
    }

    private static CheckAlert alert(UUID player, String check, String reason, int level) {
        return alert(player, check, reason, level, "");
    }

    private static CheckAlert alert(UUID player, String check, String reason, int level, String details) {
        String name = player.equals(STEVE) ? "Steve" : "Alex";
        String category = check.substring(0, check.indexOf('.'));
        String checkName = check.substring(check.indexOf('.') + 1);
        return new CheckAlert(
                "lobby",
                player,
                name,
                "1.21.11",
                new PlayerStats(45, 7, 3),
                checkName,
                category,
                "",
                reason,
                level,
                level,
                1,
                details,
                FlagGroup.named(checkName),
                true);
    }
}
