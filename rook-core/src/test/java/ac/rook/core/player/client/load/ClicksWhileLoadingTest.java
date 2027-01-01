/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.load;

import ac.rook.core.check.impl.block.place.PlaceRaycast;
import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static ac.rook.core.player.action.block.dig.DigSession.AWAY;
import static ac.rook.core.player.action.block.dig.DigSession.X;
import static ac.rook.core.player.action.block.dig.DigSession.Y;
import static ac.rook.core.player.action.block.dig.DigSession.Z;
import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.tick sends no rotation until the client has loaded: for at most 60 ticks through 1.21.10, and 30 seconds
// from 1.21.11
class ClicksWhileLoadingTest {

    @Test
    void aClickOffTheLastRotationIsNoFlagWhileTheClientLoads() {
        assertThat(flagsAfter(Release.V1_21_10, 50)).isFalse();
        assertThat(flagsAfter(Release.V1_21_11, 70)).isFalse();
        assertThat(flagsAfter(Release.V26_1, 500)).isFalse();
    }

    @Test
    void itIsOnceTheClientHasToHaveLoaded() {
        assertThat(flagsAfter(Release.V1_21_10, 70)).isTrue();
        assertThat(flagsAfter(Release.V26_1, 620)).isTrue();
    }

    private static boolean flagsAfter(Release release, int ticks) {
        DigSession session = new DigSession(release);
        respawn(session);
        for (int tick = 0; tick < ticks; tick++) {
            session.tickEnd();
        }
        session.use(X, Y, Z, Direction.NORTH);
        session.tickEnd();
        return session.level(PlaceRaycast.INFO) > 0;
    }

    private static void respawn(DigSession session) {
        session.world().confirmed(() -> {
            session.session().sendToClient(Play.Clientbound.RESPAWN, respawn -> {
                respawn.commonPlayerSpawnInfo(
                        CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
                respawn.dataToKeep(Set.of());
            });
            session.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(Vector3d.of(0.5, 64.0, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(AWAY);
                teleport.relatives(Set.of());
            });
            session.session().sendToClient(Play.Clientbound.GAME_EVENT, event -> {
                event.event(GameEvent.Type.LEVEL_CHUNKS_LOAD_START);
            });
            session.world().groundChunk(0, 0);
            session.world().block(X, Y, Z, BlockType.DIRT);
        });
        session.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        session.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, 64.0, 0.5));
            move.rotation(AWAY);
        });
        session.tickEnd();
    }
}
