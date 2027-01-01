/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event;

import ac.rook.api.RookRegistration;
import ac.rook.api.alert.event.RookAlertEvent;
import ac.rook.api.alert.event.RookVerboseAlertEvent;
import ac.rook.api.check.event.RookFlagEvent;
import ac.rook.api.check.event.RookFlaggedEvent;
import ac.rook.api.event.RookEvent;
import ac.rook.api.event.RookPriority;
import ac.rook.api.event.RookSubscriber;
import ac.rook.api.mitigation.event.RookMitigationEndEvent;
import ac.rook.api.mitigation.event.RookMitigationEvent;
import ac.rook.api.punishment.event.RookPunishmentEvent;
import ac.rook.api.user.event.RookJoinEvent;
import ac.rook.api.user.event.RookQuitEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventsTest {

    private final ApiSession session = new ApiSession();
    private final TestPlugin watcher = new TestPlugin("Watcher");
    private final Plugin plugin = watcher.plugin();
    private final List<String> heard = new ArrayList<>();

    @Test
    void aListenerOfEveryEventHearsEachOnceInTheOrderItHappens() {
        session.api().events().subscribe(plugin, RookEvent.class, event -> heard.add(name(event)));

        session.join();
        session.tickEnd();
        session.tickEnd();
        session.quit();

        assertThat(heard)
                .containsExactly(
                        "join",
                        "flag",
                        "flagged",
                        "verbose",
                        "alert",
                        "mitigation",
                        "flag",
                        "flagged",
                        "verbose",
                        "alert",
                        "punishment",
                        "mitigation",
                        "over",
                        "quit");
    }

    @Test
    void listenersAreCalledByPriorityAndThenInTheOrderTheyRegistered() {
        listen(RookPriority.HIGHEST, "highest");
        listen(RookPriority.MONITOR, "monitor");
        listen(RookPriority.NORMAL, "normal");
        listen(RookPriority.LOWEST, "lowest");
        listen(RookPriority.NORMAL, "normal again");
        session.join();

        session.tickEnd();

        assertThat(heard).containsExactly("lowest", "normal", "normal again", "highest", "monitor");
        assertThat(session.api().events().subscribers(RookFlagEvent.class))
                .extracting(RookSubscriber::priority)
                .containsExactly(
                        RookPriority.LOWEST,
                        RookPriority.NORMAL,
                        RookPriority.NORMAL,
                        RookPriority.HIGHEST,
                        RookPriority.MONITOR);
    }

    @Test
    void aMonitorHearsTheOutcomeAndOneThatIgnoresCancelledHearsNothing() {
        session.api().events().subscribe(plugin, RookFlagEvent.class, event -> event.cancelled(true));
        session.api()
                .events()
                .listen(plugin, RookFlagEvent.class)
                .priority(RookPriority.HIGH)
                .ignoreCancelled()
                .subscribe(_ -> heard.add("high"));
        session.api()
                .events()
                .listen(plugin, RookFlagEvent.class)
                .priority(RookPriority.MONITOR)
                .subscribe(event -> {
                    heard.add("monitor " + event.cancelled());
                    assertThatThrownBy(() -> event.cancelled(false)).isInstanceOf(IllegalStateException.class);
                    heard.add("monitor changed nothing");
                });
        session.join();

        session.tickEnd();

        assertThat(heard).containsExactly("monitor true", "monitor changed nothing");
    }

    @Test
    void anEventIsFinalOnceItIsDispatched() {
        List<RookFlagEvent> flags = new ArrayList<>();
        session.api().events().subscribe(plugin, RookFlagEvent.class, flags::add);
        session.join();
        session.tickEnd();

        assertThatThrownBy(() -> flags.getFirst().cancelled(true)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aClosedRegistrationHearsNoMore() {
        RookRegistration registration =
                session.api().events().subscribe(plugin, RookFlagEvent.class, event -> heard.add(name(event)));
        session.join();
        session.tickEnd();

        registration.close();
        session.tickEnd();

        assertThat(heard).containsExactly("flag");
        assertThat(registration.active()).isFalse();
        assertThat(session.api().events().subscribers(RookEvent.class)).isEmpty();
    }

    @Test
    void aPluginThatDisablesHearsNoMoreAndRegistersNoMore() {
        RookRegistration registration =
                session.api().events().subscribe(plugin, RookEvent.class, event -> heard.add(name(event)));
        session.join();

        session.disable(watcher);
        session.tickEnd();

        assertThat(heard).containsExactly("join");
        assertThat(registration.active()).isFalse();
        assertThatThrownBy(() -> session.api().events().subscribe(plugin, RookEvent.class, _ -> {}))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Plugin Watcher is not enabled");
    }

    @Test
    void aListenerThatThrowsDoesNotStopTheNext() {
        session.api().events().subscribe(plugin, RookFlagEvent.class, _ -> {
            throw new IllegalStateException("thrown by a test");
        });
        session.api().events().subscribe(plugin, RookFlagEvent.class, _ -> {
            throw new NoClassDefFoundError("thrown by a test");
        });
        session.api().events().subscribe(plugin, RookFlagEvent.class, event -> heard.add(name(event)));
        session.join();

        session.tickEnd();

        assertThat(heard).containsExactly("flag");
    }

    @Test
    void aTypeRookRaisesNoEventOfFails() {
        assertThatThrownBy(() -> session.api().events().subscribe(plugin, Unknown.class, _ -> {}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void listen(RookPriority priority, String name) {
        session.api()
                .events()
                .listen(plugin, RookFlagEvent.class)
                .priority(priority)
                .subscribe(_ -> heard.add(name));
    }

    private static String name(RookEvent event) {
        return switch (event) {
            case RookJoinEvent _ -> "join";
            case RookQuitEvent _ -> "quit";
            case RookFlagEvent _ -> "flag";
            case RookFlaggedEvent _ -> "flagged";
            case RookVerboseAlertEvent _ -> "verbose";
            case RookAlertEvent _ -> "alert";
            case RookPunishmentEvent _ -> "punishment";
            case RookMitigationEvent _ -> "mitigation";
            case RookMitigationEndEvent _ -> "over";
            default -> "unknown";
        };
    }

    private interface Unknown extends RookEvent {}
}
