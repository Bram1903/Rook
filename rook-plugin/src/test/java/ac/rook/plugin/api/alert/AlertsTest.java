/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.RookAlerts;
import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.alert.event.RookAlertEvent;
import ac.rook.api.alert.event.RookCheckAlertEvent;
import ac.rook.api.alert.event.RookConnectionAlertEvent;
import ac.rook.api.alert.event.RookPluginAlertEvent;
import ac.rook.api.alert.event.RookVerboseAlertEvent;
import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import ac.rook.core.alert.CheckAlert;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.staff.command.TestSender;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertsTest {

    private static final UUID VIEWER = new UUID(0, 9);
    private static final String[] PERMISSIONS = {
        "rook.alerts", "rook.command.verbose", "rook.command.mitigations", "rook.command.connection"
    };

    private final ApiSession session = new ApiSession();
    private final Plugin staff = new TestPlugin("Staff").plugin();
    private final List<RookCheckAlertEvent> heard = new ArrayList<>();

    @Test
    void anAlertIsHeardOnceWithItsFlagBeforeItIsSent() {
        session.api().events().subscribe(staff, RookCheckAlertEvent.class, event -> {
            assertThat(session.sent()).isEmpty();
            heard.add(event);
        });
        session.join();

        session.tickEnd();

        assertThat(heard).singleElement().satisfies(event -> {
            assertThat(event.user()).isSameAs(session.user());
            assertThat(event.check().id()).isEqualTo("cheat");
            assertThat(event.violations()).isEqualTo(1);
            assertThat(event.reason()).isEqualTo("Fast");
            assertThat(event.name()).isEqualTo("Cheat");
            assertThat(event.flagsByCheck()).isEqualTo(Map.of(event.check(), 1));
            assertThat(event.count()).isEqualTo(1);
        });
        assertThat(session.sent()).extracting(CheckAlert::check).containsExactly("Cheat");
    }

    @Test
    void aCancelledAlertIsNotSent() {
        session.api().events().subscribe(staff, RookCheckAlertEvent.class, event -> event.cancelled(true));
        session.join();

        session.tickEnd();

        assertThat(session.sent()).isEmpty();
    }

    @Test
    void theFeedsAndTheFocusSetThroughTheApiAreTheOnesAlertsGoBy() {
        RookAlerts alerts = session.api().alerts();
        assertThat(alerts.settings(VIEWER).watching(RookAlertFeed.CHECKS)).isTrue();
        assertThat(alerts.settings(VIEWER).watching(RookAlertFeed.VERBOSE)).isFalse();

        alerts.settings(VIEWER).watching(staff, RookAlertFeed.CHECKS, false);
        alerts.settings(VIEWER).watching(staff, RookAlertFeed.VERBOSE, true);
        alerts.settings(VIEWER).focus(staff, ApiSession.PLAYER);

        assertThat(session.viewers().checks().on(VIEWER)).isFalse();
        assertThat(session.viewers().seesVerboseOf(VIEWER, ApiSession.PLAYER)).isTrue();
        assertThat(session.viewers().seesVerboseOf(VIEWER, new UUID(0, 1))).isFalse();
        alerts.settings(VIEWER).unfocus(staff);
        assertThat(alerts.settings(VIEWER).focus()).isEmpty();
        assertThat(session.viewers().seesVerboseOf(VIEWER, new UUID(0, 1))).isTrue();
    }

    @Test
    void connectionAlertsAndTestAlertsAreOffUntilSwitchedOnThroughTheApi() {
        assertThat(session.api().alerts().settings(VIEWER).watching(RookAlertFeed.CONNECTION))
                .isFalse();
        assertThat(session.api().alerts().settings(VIEWER).testAlerts()).isFalse();

        session.api().alerts().settings(VIEWER).watching(staff, RookAlertFeed.CONNECTION, true);
        session.api().alerts().settings(VIEWER).testAlerts(staff, true);

        assertThat(session.viewers().connections().on(VIEWER)).isTrue();
        assertThat(session.viewers().tests().on(VIEWER)).isTrue();
    }

    @Test
    void aTesterIsSentTheirFlagEvenWhereItsAlertIsCancelled() {
        session.api().events().subscribe(staff, RookCheckAlertEvent.class, event -> event.cancelled(true));
        session.api().alerts().settings(ApiSession.PLAYER).testAlerts(staff, true);
        session.join();

        session.tickEnd();

        assertThat(session.tested()).extracting(CheckAlert::check).containsExactly("Cheat");
        assertThat(session.sent()).isEmpty();
    }

    @Test
    void aConnectionAlertIsHeardWithWhatTheLimitTookAndIsNoCheckAlert() {
        List<RookConnectionAlertEvent> connections = new ArrayList<>();
        session.api().events().subscribe(staff, RookCheckAlertEvent.class, heard::add);
        session.api().events().subscribe(staff, RookConnectionAlertEvent.class, connections::add);
        session.join();

        assertThat(session.limitAHit()).isTrue();

        assertThat(heard).isEmpty();
        assertThat(connections).singleElement().satisfies(event -> {
            assertThat(event.user()).isSameAs(session.user());
            assertThat(event.limit()).isEqualTo(RookLimit.LAG_SPIKE);
            assertThat(event.action()).isEqualTo(RookLimitAction.ATTACK);
            assertThat(event.details()).isEqualTo("no response for 3050 ms");
            assertThat(event.limitName()).isEqualTo("Lag Spike");
            assertThat(event.actionName()).isEqualTo("Hit cancelled");
            assertThat(event.count()).isEqualTo(1);
        });
        assertThat(session.sentConnections()).hasSize(1);
        assertThat(session.sent()).isEmpty();
    }

    @Test
    void aCancelledConnectionAlertIsNotSentThoughTheHitIsCancelled() {
        session.api().events().subscribe(staff, RookConnectionAlertEvent.class, event -> event.cancelled(true));
        session.join();

        assertThat(session.limitAHit()).isTrue();

        assertThat(session.sentConnections()).isEmpty();
    }

    @Test
    void aPluginsAlertIsSentAsAlertsOfChecksAreUnderThePluginsName() {
        session.api().events().subscribe(staff, RookCheckAlertEvent.class, heard::add);
        session.join();

        session.api()
                .alerts()
                .send(
                        staff,
                        session.user(),
                        RookPluginAlert.builder("Spectate")
                                .description("Watched by staff")
                                .reason("Recording")
                                .violations(3)
                                .build());

        assertThat(heard).isEmpty();
        assertThat(session.sent()).singleElement().satisfies(alert -> {
            assertThat(alert.server()).isEqualTo("lobby");
            assertThat(alert.uniqueId()).isEqualTo(ApiSession.PLAYER);
            assertThat(alert.player()).isEqualTo("Steve");
            assertThat(alert.client()).isEqualTo(session.user().clientVersion().name());
            assertThat(alert.check()).isEqualTo("Spectate");
            assertThat(alert.category()).isEqualTo("Staff");
            assertThat(alert.description()).isEqualTo("Watched by staff");
            assertThat(alert.reason()).isEqualTo("Recording");
            assertThat(alert.level()).isEqualTo(3);
        });
    }

    @Test
    void anAlertOfAnotherServerIsShownOnlyToWhoWatchesItsFeedAndHasItsPermission() {
        List<String> forwarded = new ArrayList<>();
        session.api()
                .events()
                .subscribe(
                        staff,
                        RookAlertEvent.class,
                        event -> forwarded.add(
                                event.snapshot().with("server", "arena").toJson()));
        session.join();
        session.tickEnd();
        session.alertOfALastingMitigation();
        session.limitAHit();

        ApiSession lobby = new ApiSession();
        List<RookAlertEvent> raised = new ArrayList<>();
        lobby.api().events().subscribe(staff, RookAlertEvent.class, raised::add);
        Map<RookAlertFeed, TestSender> watchers = new EnumMap<>(RookAlertFeed.class);
        for (RookAlertFeed feed : RookAlertFeed.values()) {
            watchers.put(feed, watcher(lobby, feed, PERMISSIONS));
        }
        TestSender noPermission = watcher(lobby, RookAlertFeed.VERBOSE);

        forwarded.forEach(json -> lobby.api().alerts().show(RookAlertSnapshot.fromJson(json)));

        assertThat(watchers.get(RookAlertFeed.CHECKS).messages())
                .containsExactly("♜ Rook » Steve failed Cheat (Fast) VL[1] @ arena");
        assertThat(watchers.get(RookAlertFeed.VERBOSE).messages())
                .containsExactly("♜ Rook » Steve failed Cheat (Fast) VL[1] @ arena");
        assertThat(watchers.get(RookAlertFeed.MITIGATIONS).messages())
                .singleElement()
                .asString()
                .startsWith("♜ Rook » Steve ")
                .endsWith("[Cheat] @ arena");
        assertThat(watchers.get(RookAlertFeed.CONNECTION).messages())
                .containsExactly("♜ Rook » Steve Lag Spike [Hit cancelled] @ arena");
        assertThat(noPermission.messages()).isEmpty();
        assertThat(raised).isEmpty();
    }

    @Test
    void aPluginChangesWhatAnAlertSaysAndLeavesOutWhatItWants() {
        TestSender watcher = watcher(session, RookAlertFeed.CHECKS, PERMISSIONS);
        RookAlerts alerts = session.api().alerts();
        session.api().events().subscribe(staff, RookCheckAlertEvent.class, event -> {
            event.cancelled(true);
            alerts.show(event.snapshot().with("player", "Someone").without("reason"));
        });
        session.join();

        session.tickEnd();

        assertThat(watcher.messages()).containsExactly("♜ Rook » Someone failed Cheat VL[1]");
    }

    @Test
    void theHoverLeavesOutTheLinesOfWhatAnAlertDoesNotHave() {
        RookAlertSnapshot alert = RookAlertSnapshot.of(
                RookAlertFeed.CHECKS, VIEWER, Map.of("player", "Alex", "check", "Reach", "level", "4"));

        Component message = session.api().alerts().message(alert);

        assertThat(plain(message)).isEqualTo("♜ Rook » Alex failed Reach VL[4]");
        assertThat(plain((Component) message.hoverEvent().value()).split("\n"))
                .filteredOn(line -> !line.isEmpty())
                .containsExactly("Click to copy Alex");
    }

    @Test
    void aMessageOfAPluginIsShownToWhoSeesTheFeedAndThePlayer() {
        TestSender watcher = watcher(session, RookAlertFeed.MITIGATIONS, PERMISSIONS);
        TestSender focused = watcher(session, RookAlertFeed.CHECKS, PERMISSIONS);
        RookAlerts alerts = session.api().alerts();
        alerts.settings(focused.uniqueId()).focus(staff, VIEWER);

        alerts.show(RookAlertFeed.MITIGATIONS, ApiSession.PLAYER, Component.text("Frozen on arena"));
        alerts.show(RookAlertFeed.CHECKS, ApiSession.PLAYER, Component.text("Not their player"));

        assertThat(watcher.messages()).containsExactly("Frozen on arena");
        assertThat(focused.messages()).isEmpty();
        assertThat(alerts.viewers(RookAlertFeed.CHECKS, VIEWER)).containsExactly(focused.uniqueId());
        assertThat(alerts.viewers(RookAlertFeed.CHECKS, ApiSession.PLAYER)).isEmpty();
    }

    @Test
    void whatIsNoAlertIsRejected() {
        for (String wrong : List.of("", "[]", "{}", "{\"feed\":\"CHECKS\"}", "{\"feed\":\"x\",\"values\":{}}")) {
            assertThatThrownBy(() -> RookAlertSnapshot.fromJson(wrong)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void aCancelledVerboseAlertIsNotShown() {
        TestSender watcher = watcher(session, RookAlertFeed.VERBOSE, PERMISSIONS);
        session.join();
        session.tickEnd();
        assertThat(watcher.messages()).hasSize(1);

        session.api().events().subscribe(staff, RookVerboseAlertEvent.class, event -> event.cancelled(true));
        session.tickEnd();

        assertThat(watcher.messages()).hasSize(1);
    }

    @Test
    void anotherPluginHearsAPluginsAlertAmongAllAlertsAndCancelsIt() {
        List<RookAlertEvent> alerts = new ArrayList<>();
        RookPluginAlert spectate = RookPluginAlert.builder("Spectate").build();
        session.api().events().subscribe(staff, RookAlertEvent.class, event -> {
            alerts.add(event);
            event.cancelled(event instanceof RookPluginAlertEvent);
        });
        session.join();

        session.tickEnd();
        session.api().alerts().send(new TestPlugin("Arena").plugin(), session.user(), spectate);

        assertThat(alerts)
                .extracting(RookAlertEvent::feed)
                .containsExactly(RookAlertFeed.VERBOSE, RookAlertFeed.CHECKS, RookAlertFeed.CHECKS);
        assertThat(alerts.getLast()).isInstanceOfSatisfying(RookPluginAlertEvent.class, event -> {
            assertThat(event.plugin().getName()).isEqualTo("Arena");
            assertThat(event.alert()).isSameAs(spectate);
            assertThat(event.count()).isEqualTo(1);
        });
        assertThat(session.sent()).extracting(CheckAlert::check).containsExactly("Cheat");
    }

    private static String plain(Component message) {
        return PlainTextComponentSerializer.plainText().serialize(message);
    }

    // watches one feed alone
    private TestSender watcher(ApiSession session, RookAlertFeed watched, String... permissions) {
        TestSender watcher = TestSender.player(watched + "-" + permissions.length, permissions);
        for (RookAlertFeed feed : RookAlertFeed.values()) {
            session.api().alerts().settings(watcher.uniqueId()).watching(staff, feed, feed == watched);
        }
        session.online().add(watcher.player());
        return watcher;
    }
}
