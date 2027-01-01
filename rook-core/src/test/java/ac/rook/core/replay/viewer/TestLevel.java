/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.world.TestChunks;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.Set;

// a recorded level of nine chunks, with a block of stone the player at 8.5 64 8.5 looks at from two blocks away
final class TestLevel {

    static final Vector3d STANDING = Vector3d.of(8.5, 64.0, 8.5);

    private static final int GROUND_SECTION = 8;

    private TestLevel() {}

    // a client keeps its chunks where the dimension stays the same
    static void respawn(RecordedConnection recorded, String dimension) {
        recorded.clientbound(Play.Clientbound.RESPAWN, respawn -> {
            respawn.commonPlayerSpawnInfo(CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD)
                    .withDimension(new Dimension(Identifier.parse(dimension))));
            respawn.dataToKeep(Set.of());
        });
        acknowledged(recorded);
    }

    static void load(RecordedConnection recorded) {
        TestChunks chunks = new TestChunks(recorded.player().user().data());
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                load(recorded, chunks, x, z);
            }
        }
        recorded.clientbound(Play.Clientbound.PLAYER_POSITION, TestLevel::teleport);
        recorded.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(STANDING);
            accept.rotation(new Rotation(0.0F, 0.0F));
        });
        acknowledged(recorded);
    }

    private static void load(RecordedConnection recorded, TestChunks chunks, int x, int z) {
        recorded.clientbound(
                Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT,
                chunk -> chunks.fill(chunk, x, z, sections -> {
                    for (int y = 0; y < 2; y++) {
                        sections.get(GROUND_SECTION).blockStates().set(8, y, 11, chunks.state(BlockType.STONE));
                    }
                }));
    }

    private static void teleport(PlayerPosition position) {
        position.id(1);
        position.position(STANDING);
        position.motion(Vector3d.of(0.0, 0.0, 0.0));
        position.rotation(new Rotation(0.0F, 0.0F));
        position.relatives(Set.of());
    }

    // a recording is played in the order the client confirmed
    private static void acknowledged(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(1));
        recorded.serverbound(Play.Serverbound.PONG, pong -> pong.id(1));
        recorded.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
    }
}
