/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.world.TestChunks;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

class CameraBehindPlayerTest {

    private static final int GROUND = 64;
    private static final int GROUND_SECTION = 8;

    @TempDir
    private Path folder;

    // the player at z 8.5 looks south, so the camera is north of them
    static Stream<Arguments> walls() {
        return Stream.of(
                Arguments.of(BlockType.STONE, GROUND + 1, 7, 8.30),
                Arguments.of(BlockType.STONE, GROUND + 1, 6, 7.30),
                Arguments.of(BlockType.STONE, GROUND + 1, 5, 7.00),
                Arguments.of(BlockType.STONE, GROUND, 7, 7.00),
                Arguments.of(BlockType.OAK_FENCE, GROUND + 1, 7, 7.92),
                Arguments.of(BlockType.SHORT_GRASS, GROUND + 1, 7, 7.00));
    }

    @ParameterizedTest
    @MethodSource("walls")
    void staysOutOfAWall(BlockType wall, int y, int z, double cameraZ) {
        RecordedConnection viewer = new RecordedConnection(folder, Release.V1_21_11);
        viewer.loginIntoPlay(Release.V1_21_11);
        TestChunks chunks = new TestChunks(viewer.player().user().data());

        ShownReplay replay = TestReplay.open(folder, viewer, recorded -> {
            recorded.clientbound(
                    Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT,
                    chunk -> chunks.fill(
                            chunk,
                            0,
                            0,
                            sections -> sections.get(GROUND_SECTION)
                                    .blockStates()
                                    .set(8, y - GROUND, z, chunks.state(wall))));
            stand(recorded);
        });

        assertThat(replay.view().range().behindPlayer().z()).isCloseTo(cameraZ, offset(0.01));
    }

    private static void stand(RecordedConnection recorded) {
        Vector3d position = Vector3d.of(8.5, GROUND, 8.5);
        recorded.clientbound(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(position);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        });
        recorded.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(1));
        recorded.serverbound(Play.Serverbound.PONG, pong -> pong.id(1));
        recorded.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
    }
}
