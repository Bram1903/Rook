/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.vehicle;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.world.TestChunks;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class InterpolationTargetTest {

    private static final int WALL_SECTION = 8; // y 64 to 80 of the overworld

    @TempDir
    private Path folder;

    @Test
    void aMountLeftAlmostNoHeightOrAnEndlessFallIsNotMovedAlongAWall() {
        RecordedConnection connection = new RecordedConnection(folder, Release.V1_21_11);
        connection.loginIntoPlay(Release.V1_21_11);
        RookPlayer player = Objects.requireNonNull(connection.player());
        TestChunks chunks = new TestChunks(player.user().data());
        connection.clientbound(
                Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT,
                chunk -> chunks.fill(chunk, 0, 0, sections -> {
                    for (int y = 0; y < 16; y++) {
                        wall(chunks, sections.get(WALL_SECTION), y);
                    }
                }));
        connection.clientbound(Play.Clientbound.PING, ping -> ping.id(5));
        connection.serverbound(Play.Serverbound.PONG, pong -> pong.id(5));
        InterpolationTarget target = new InterpolationTarget(
                new BlockCollisionQuery(player.world(), player.user().protocol()));

        assertThat(moved(target, 0.9, -3.0).x().max()).isEqualTo(0.0);
        assertThat(moved(target, 0.9, -1.0E300).x().max()).isEqualTo(1.0);
        for (double fall : new double[] {-3.0, -1.0E300, Double.NEGATIVE_INFINITY, Double.NaN}) {
            assertThat(moved(target, 1.0E-7, fall).x().max()).isEqualTo(1.0);
        }
    }

    private static Area moved(InterpolationTarget target, double height, double fall) {
        MutableBox mount = MutableBox.of(8.2, 70.0, 8.2, 9.0, 70.0 + height, 8.8);
        MutableBox end = MutableBox.of(8.2, 70.0, 8.2, 9.0, 70.9, 8.8);
        Area falls = new Area();
        falls.y().set(fall, 0.0);
        falls.x().set(-1.0, 1.0);
        return assertTimeoutPreemptively(Duration.ofSeconds(2), () -> target.moved(mount, end, falls, 1.0));
    }

    private static void wall(TestChunks chunks, ChunkSection section, int y) {
        for (int z = 7; z < 10; z++) {
            section.blockStates().set(9, y, z, chunks.state(BlockType.STONE));
        }
    }
}
