/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelParticles;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ParticleLimitTest {

    private static final long TICK = TimeUnit.MILLISECONDS.toNanos(50);

    private final List<Integer> counts = new ArrayList<>();

    @TempDir
    private Path folder;

    @Test
    void aViewerGetsNoMoreParticlesThanAClientShows() throws IOException {
        RecordedConnection viewer = new RecordedConnection(folder, Release.V26_2);
        viewer.loginIntoPlay(Release.V26_2);
        viewer.rook()
                .events(Position.CLIENT)
                .after(Play.Clientbound.LEVEL_PARTICLES, (packet, _) -> counts.add(packet.count()));
        ShownReplay replay = TestReplay.open(folder, viewer, ParticleLimitTest::sendParticles);
        new ReplayViewers(viewer.rook())
                .enter(
                        Objects.requireNonNull(viewer.player()),
                        TestReplay.request(replay, new ServerLog(new ArrayList<>())));

        for (int tick = 1; tick <= 100; tick++) {
            replay.replay().advance(tick * TICK);
            viewer.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
            viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }

        assertThat(counts).containsExactly(0, 40, 16_384 - 41, 40);
    }

    private static void sendParticles(RecordedConnection recorded) {
        TestLevel.load(recorded);
        recorded.advanceTo(TimeUnit.SECONDS.toNanos(1));
        send(recorded, 0);
        send(recorded, 40);
        send(recorded, Integer.MAX_VALUE);
        send(recorded, 40);
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(2));
        recorded.serverbound(Play.Serverbound.PONG, pong -> pong.id(2));
        recorded.advanceTo(TimeUnit.SECONDS.toNanos(2));
        send(recorded, 40);
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(3));
        recorded.serverbound(Play.Serverbound.PONG, pong -> pong.id(3));
        recorded.advanceTo(TimeUnit.SECONDS.toNanos(3));
        recorded.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
    }

    private static void send(RecordedConnection recorded, int count) {
        recorded.clientbound(Play.Clientbound.LEVEL_PARTICLES, particles -> particles(particles, count));
    }

    private static void particles(LevelParticles particles, int count) {
        particles.particle(Particle.of(ParticleType.SMOKE));
        particles.position(TestLevel.STANDING);
        particles.distance(new Vector3f(0.0F, 0.0F, 0.0F));
        particles.maxSpeed(new Vector3f(0.0F, 0.0F, 0.0F));
        particles.count(count);
    }
}
