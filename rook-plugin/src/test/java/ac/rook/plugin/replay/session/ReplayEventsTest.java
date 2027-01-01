/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import ac.rook.api.replay.event.RookReplayEvent;
import ac.rook.api.replay.event.RookReplayStartEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.api.replay.ActiveReplays;
import ac.rook.plugin.api.replay.PaperReplay;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReplayEventsTest {

    private final ApiSession session = new ApiSession();
    private final TestPlugin arena = new TestPlugin("Arena");
    private final ActiveReplays replays = new ActiveReplays();
    private final ReplayEvents events = new ReplayEvents(session.events(), replays);

    private RookUser host;
    private RookUser guest;
    private PaperReplay replay;

    @BeforeEach
    void join() {
        session.join();
        host = session.user();
        session.quit();
        session.join();
        guest = session.user();
        replay = new PaperReplay(Path.of("alex.rook"), "Alex", host);
    }

    @Test
    void aReplayIsListedWithItsHostAndGuestsUntilTheHostLeaves() {
        assertThat(events.enter(host, replay)).isEmpty();
        assertThat(events.enter(guest, replay)).isEmpty();

        assertThat(replays.list()).containsExactly(replay);
        assertThat(replay.active()).isTrue();
        assertThat(replay.guests()).containsExactly(guest);
        assertThat(host.replay()).contains(replay);
        assertThat(guest.replay()).contains(replay);

        events.left(host, replay);
        assertThat(replays.list()).isEmpty();
        assertThat(replay.active()).isFalse();
        assertThat(host.replay()).isEmpty();

        events.left(guest, replay);
        assertThat(replay.guests()).isEmpty();
        assertThat(guest.replay()).isEmpty();
    }

    @Test
    void aPlayerWhoseStartIsCancelledIsInNoReplay() {
        session.api().events().subscribe(arena.plugin(), RookReplayStartEvent.class, event -> event.cancelled(true));

        assertThat(events.enter(host, replay)).contains("Arena");

        assertThat(replays.list()).isEmpty();
        assertThat(host.replay()).isEmpty();
    }

    @Test
    void eachEventHasTheReplayAsItIsThen() {
        List<String> heard = new ArrayList<>();
        session.api()
                .events()
                .subscribe(
                        arena.plugin(),
                        RookReplayEvent.class,
                        event -> heard.add(event.replay().recordedPlayer()
                                + " " + event.replay().active()
                                + " " + event.replay().guests().contains(event.user())));

        events.enter(host, replay);
        events.enter(guest, replay);
        events.left(guest, replay);
        events.left(host, replay);

        assertThat(heard).containsExactly("Alex false false", "Alex true false", "Alex true false", "Alex false false");
    }
}
