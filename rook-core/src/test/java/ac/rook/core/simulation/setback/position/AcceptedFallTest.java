/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AcceptedFallTest {

    @Test
    void aBlockOfTheTagOnTheWayStartsItAgain() {
        assertThat(fallenPast(BlockType.AIR)).isEqualTo(3.5);
        assertThat(fallenPast(BlockType.LADDER)).isZero();
    }

    private static double fallenPast(BlockType block) {
        WorldSession session = new WorldSession(Release.V26_4);
        session.confirmed(() -> session.groundChunk(0, 0));
        session.confirmed(() -> session.block(8, 68, 8, block));
        session.standAt(8.5, 64.0, 8.5);
        fallTo(session, 70.0);
        fallTo(session, 66.5);

        AcceptedFall fall = new AcceptedFall();
        fall.add(session.player().simulation().result().tick());
        return fall.fallen();
    }

    private static void fallTo(WorldSession session, double y) {
        session.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(8.5, y, 8.5));
            move.onGround(false);
        });
        session.session().tickEnd();
    }
}
