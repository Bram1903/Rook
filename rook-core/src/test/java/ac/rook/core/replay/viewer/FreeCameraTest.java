/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

class FreeCameraTest {

    private static final long TICK = TimeUnit.MILLISECONDS.toNanos(50);
    private static final int VIEW_DISTANCE = 8;
    private static final int FLIGHT_TICKS = 200;
    private static final double FLIGHT = 140.0;
    private static final double TELEPORT = 950.0;
    private static final int END_TICK = 260;

    private final List<Teleport> teleports = new ArrayList<>();

    @TempDir
    private Path folder;

    private long now;

    static Stream<Release> releases() {
        return Stream.of(Release.V1_21_4, Release.V1_21_11, Release.V26_4);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void isPutBehindAPlayerFurtherAwayThanTheViewDistance(Release release) throws IOException {
        RecordedConnection viewer = connect(release);
        ShownReplay replay = enter(viewer);
        accept(viewer, teleports.getFirst());

        for (int tick = 1; tick <= END_TICK; tick++) {
            int before = teleports.size();
            replay.replay().advance(tick * TICK);
            viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
            if (teleports.size() > before) {
                accept(viewer, teleports.getLast());
            }
        }

        assertThat(teleports).hasSize(3);
        assertThat(teleports.get(1).x()).isBetween(VIEW_DISTANCE * 16.0 - 2.0, FLIGHT);
        assertThat(teleports.get(2).x()).isCloseTo(FLIGHT + TELEPORT, offset(2.0));
    }

    @ParameterizedTest
    @MethodSource("releases")
    void isNotReadUntilTheClientAcceptsItsTeleport(Release release) throws IOException {
        RecordedConnection viewer = connect(release);
        ShownReplay replay = enter(viewer);
        accept(viewer, teleports.getFirst());

        for (int tick = 1; tick <= END_TICK; tick++) {
            replay.replay().advance(tick * TICK);
            move(viewer, 0.0);
            viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }
        assertThat(teleports).hasSize(2);

        viewer.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept(accept, teleports.getFirst()));
        move(viewer, 0.0);
        viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        assertThat(teleports).hasSize(2);

        accept(viewer, teleports.getLast());
        viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        assertThat(teleports).hasSize(3);
        assertThat(teleports).extracting(Teleport::id).doesNotHaveDuplicates().allMatch(id -> id < 0);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void staysWhereItIsAfterASeekNearby(Release release) throws IOException {
        RecordedConnection viewer = connect(release);
        ShownReplay replay = enter(viewer);
        accept(viewer, teleports.getFirst());
        play(viewer, replay);

        seek(viewer, replay, Duration.ofSeconds(4));
        assertThat(teleports).hasSize(1);
        seek(viewer, replay, Duration.ofSeconds(12));
        assertThat(teleports).hasSize(2);
        accept(viewer, teleports.getLast());
        seek(viewer, replay, Duration.ofSeconds(11));
        assertThat(teleports).hasSize(2);
        seek(viewer, replay, Duration.ofSeconds(1));
        assertThat(teleports).hasSize(3);
        assertThat(teleports.getLast().x()).isCloseTo(FLIGHT / 10, offset(2.0));
    }

    private void seek(RecordedConnection viewer, ShownReplay replay, Duration to) throws IOException {
        replay.replay().seekTo(to);
        replay.replay().advance(now += TICK);
        assertThat(replay.status().nanos()).isEqualTo(to.toNanos());
        viewer.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
        play(viewer, replay);
    }

    // until the client has loaded
    private void play(RecordedConnection viewer, ShownReplay replay) throws IOException {
        for (int tick = 0; tick < 7; tick++) {
            viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
            replay.replay().advance(now += TICK);
        }
    }

    private RecordedConnection connect(Release release) {
        RecordedConnection viewer = new RecordedConnection(folder, release);
        viewer.loginIntoPlay(release);
        viewer.rook()
                .events(Position.CLIENT)
                .after(
                        Play.Clientbound.PLAYER_POSITION,
                        (packet, _) -> teleports.add(new Teleport(packet.id(), packet.x())));
        return viewer;
    }

    private ShownReplay enter(RecordedConnection viewer) {
        ShownReplay replay = TestReplay.open(folder, viewer, FreeCameraTest::flyAndTeleport);
        new ReplayViewers(viewer.rook()).enter(viewer.player(), TestReplay.request(replay, new SilentServer()));
        viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        viewer.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
        return replay;
    }

    private static void flyAndTeleport(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.SET_CHUNK_CACHE_RADIUS, radius -> radius.radius(VIEW_DISTANCE));
        recorded.clientbound(Play.Clientbound.PLAYER_POSITION, position -> teleport(position, 1, 0.0));
        recorded.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept(accept, 1, 0.0));
        pingAndPong(recorded);
        for (int tick = 1; tick <= END_TICK; tick++) {
            recorded.advanceTo(tick * TICK);
            if (tick < FLIGHT_TICKS) {
                move(recorded, FLIGHT * tick / FLIGHT_TICKS);
            } else if (tick == FLIGHT_TICKS) {
                recorded.clientbound(
                        Play.Clientbound.PLAYER_POSITION, position -> teleport(position, 2, FLIGHT + TELEPORT));
                recorded.serverbound(
                        Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept(accept, 2, FLIGHT + TELEPORT));
                move(recorded, FLIGHT + TELEPORT);
                pingAndPong(recorded);
            }
            recorded.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }
    }

    private static void pingAndPong(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(1));
        recorded.serverbound(Play.Serverbound.PONG, pong -> pong.id(1));
    }

    private static void teleport(PlayerPosition position, int id, double x) {
        position.id(id);
        position.position(Vector3d.of(x, 64.0, 0.0));
        position.motion(Vector3d.of(0.0, 0.0, 0.0));
        position.rotation(new Rotation(0.0F, 0.0F));
        position.relatives(Set.of());
    }

    private static void accept(RecordedConnection viewer, Teleport teleport) {
        viewer.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept(accept, teleport));
        move(viewer, teleport.x());
    }

    private static void accept(AcceptTeleportation accept, Teleport teleport) {
        accept(accept, teleport.id(), teleport.x());
    }

    // the position and the rotation are left out before 26.3
    private static void accept(AcceptTeleportation accept, int id, double x) {
        accept.id(id);
        accept.position(Vector3d.of(x, 64.0, 0.0));
        accept.rotation(new Rotation(0.0F, 0.0F));
    }

    private static void move(RecordedConnection connection, double x) {
        connection.serverbound(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(x, 64.0, 0.0)));
    }

    private record Teleport(int id, double x) {}
}
