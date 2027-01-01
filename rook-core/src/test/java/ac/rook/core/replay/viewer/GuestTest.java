/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.shared.SharedReplay;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GuestTest {

    private static final int TICKS_TO_LOAD = 7;

    private final List<String> hostServer = new ArrayList<>();
    private final List<String> guestServer = new ArrayList<>();

    @TempDir
    private Path folder;

    private RecordedConnection host;
    private RecordedConnection guest;
    private SharedReplay replay;
    private ReplayViewer guestViewer;
    private long now;

    @BeforeEach
    void bothWatch() throws Exception {
        host = connect();
        guest = connect();
        replay = TestReplay.share(folder, host, GuestTest::teleportHalfway);
        enter(host, replay.host(), hostServer);
        ready(host);
        var joined = replay.join(
                SceneViewer::of, Objects.requireNonNull(guest.player()).user());
        advance();
        guestViewer = enter(guest, joined.get().orElseThrow(), guestServer);
        assertThat(guestServer).containsExactly("entered");
    }

    @Test
    void aGuestLeavesAlone() throws Exception {
        guestViewer.leave();
        advance();

        assertThat(guestServer).containsExactly("entered", "send world");
        assertThat(hostServer).containsExactly("entered");
        assertThat(replay.stopped()).isFalse();
    }

    @Test
    void theHostTakesEverybodyBack() throws Exception {
        replay.host().stop();
        replay.run();

        assertThat(guestServer).containsExactly("entered", "send world");
    }

    @Test
    void aGuestWhoQuitsLeavesTheHostWatching() throws Exception {
        guestViewer.abandon();
        advance();

        assertThat(guestServer).containsExactly("entered", "ended");
        assertThat(replay.stopped()).isFalse();
    }

    @Test
    void aGuestComesInAfterTheReplayEnded() throws Exception {
        RecordedConnection late = connect();
        var joined = replay.join(
                SceneViewer::of, Objects.requireNonNull(late.player()).user());
        advance();
        replay.stop();
        replay.run();

        List<String> lateServer = new ArrayList<>();
        enter(late, joined.get().orElseThrow(), lateServer);

        assertThat(lateServer).containsExactly("entered", "send world");
    }

    @Test
    void aSeekWaitsForAGuestWhoStillLoads() throws Exception {
        List<PacketType<?>> toHost = sentTo(host);
        List<PacketType<?>> toGuest = sentTo(guest);
        replay.host().replay().seekTo(Duration.ofSeconds(1));
        advance();
        ready(host);
        advance();
        assertThat(toHost).isNotEmpty();
        assertThat(toGuest).isEmpty();

        ready(guest);
        advance();

        assertThat(toGuest).containsAll(toHost);
        assertThat(guestServer).containsExactly("entered");
    }

    private void advance() throws Exception {
        now += Duration.ofMillis(10).toNanos();
        replay.host().replay().advance(now);
    }

    private static List<PacketType<?>> sentTo(RecordedConnection connection) {
        List<PacketType<?>> sent = new ArrayList<>();
        connection
                .rook()
                .events(Position.CLIENT)
                .after(PacketTypes.of(Play.Clientbound.types()), (packet, _) -> sent.add(packet.type()));
        return sent;
    }

    private RecordedConnection connect() {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_3);
        connection.loginIntoPlay(Release.V26_3);
        return connection;
    }

    private static ReplayViewer enter(RecordedConnection connection, ShownReplay shown, List<String> server) {
        ReplayViewer viewer = new ReplayViewers(connection.rook())
                .enter(Objects.requireNonNull(connection.player()), TestReplay.request(shown, new ServerLog(server)));
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        return viewer;
    }

    private static void ready(RecordedConnection connection) {
        connection.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
        for (int tick = 0; tick < TICKS_TO_LOAD; tick++) {
            connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }
    }

    private static void teleportHalfway(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.PLAYER_POSITION, position -> teleport(position, 1, 0.5));
        recorded.advanceTo(Duration.ofSeconds(1).toNanos());
        recorded.clientbound(Play.Clientbound.PLAYER_POSITION, position -> teleport(position, 2, 90.5));
        recorded.advanceTo(Duration.ofSeconds(2).toNanos());
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(1));
    }

    private static void teleport(PlayerPosition position, int id, double x) {
        position.id(id);
        position.position(Vector3d.of(x, 64.0, 0.5));
        position.motion(Vector3d.of(0.0, 0.0, 0.0));
        position.rotation(new Rotation(0.0F, 0.0F));
        position.relatives(Set.of());
    }
}
