/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

class SeekLimitsTest {

    private static final Duration FIVE_SECONDS = Duration.ofSeconds(5);
    private static final Offset<Double> SOON = offset(0.001);
    private static final long TICK = TimeUnit.MILLISECONDS.toNanos(50);

    @TempDir
    private Path folder;

    private RecordedConnection viewer;
    private ShownReplay replay;
    private long now;

    @BeforeEach
    void enter() throws IOException {
        viewer = new RecordedConnection(folder, Release.V26_4);
        viewer.loginIntoPlay(Release.V26_4);
        replay = TestReplay.open(folder, viewer, SeekLimitsTest::respawnOnce);
        new ReplayViewers(viewer.rook()).enter(viewer.player(), TestReplay.request(replay, new SilentServer()));
        load();
        replay.replay().togglePause();
    }

    @Test
    void stopsWhereTheFirstWorldIsLoaded() throws IOException {
        for (int press = 0; press < 6; press++) {
            replay.replay().seekBy(FIVE_SECONDS.negated());
        }
        load();
        assertThat(seconds()).isCloseTo(2.0, SOON);

        replay.replay().seekBy(FIVE_SECONDS.negated());
        load();
        assertThat(seconds()).isCloseTo(2.0, SOON);
    }

    @Test
    void stopsAtTheLastMomentOfTheLastWorld() throws IOException {
        for (int press = 0; press < 6; press++) {
            replay.replay().seekBy(FIVE_SECONDS);
        }
        load();
        assertThat(replay.status().nanos()).isEqualTo(replay.status().lengthNanos());
        assertThat(seconds()).isCloseTo(14.0, SOON);
    }

    @Test
    void goesPastTheMomentsWithoutAWorldTheWayItWent() throws IOException {
        replay.replay().seekTo(Duration.ofSeconds(9));
        load();
        assertThat(seconds()).isCloseTo(10.0, SOON);

        replay.replay().stepBack();
        load();
        assertThat(seconds()).isCloseTo(8.0, SOON);
    }

    private double seconds() {
        return replay.status().nanos() / 1.0E9;
    }

    private void load() throws IOException {
        for (int tick = 0; tick < 8; tick++) {
            replay.replay().advance(now += TICK);
            viewer.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
            viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }
    }

    // a world from 2 to 8 and from 10 to 14 seconds
    private static void respawnOnce(RecordedConnection recorded) {
        advanceTo(recorded, 2);
        TestLevel.load(recorded);
        advanceTo(recorded, 8);
        TestLevel.respawn(recorded, "test:second");
        advanceTo(recorded, 10);
        TestLevel.load(recorded);
        advanceTo(recorded, 14);
        TestLevel.respawn(recorded, "test:third");
        advanceTo(recorded, 16);
        recorded.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
    }

    private static void advanceTo(RecordedConnection recorded, long seconds) {
        recorded.advanceTo(TimeUnit.SECONDS.toNanos(seconds));
    }
}
