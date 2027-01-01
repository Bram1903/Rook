/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.ground;

import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// far out, where Entity.getBoundingBox rounds by more than it does near the spawn
class FarOutGroundTest {

    private static final int CHUNK = 531_250;
    private static final int WALL = CHUNK * 16 + 2;
    private static final double AT_WALL = WALL - (double) 0.3F; // half of Player.STANDING_DIMENSIONS
    private static final double GROUND = 64.0;

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @BeforeEach
    void stand() {
        world.confirmed(() -> world.center(CHUNK, 0));
        world.confirmed(() -> world.groundChunk(CHUNK, 0));
        world.confirmed(() -> {
            for (int y = 64; y < 70; y++) {
                world.block(WALL, y, 8, BlockType.STONE);
            }
        });
        world.standAt(AT_WALL, GROUND, 8.5);
        world.standAt(AT_WALL, GROUND, 8.5);
    }

    @Test
    void aWallBesideThePlayerIsNoGround() {
        for (double height : new double[] {0.42, 0.7532}) {
            world.confirmed(() -> {});
            move(AT_WALL, GROUND + height, false);
            world.session().tickEnd();
        }
        move(AT_WALL, GROUND + 1.0, true);

        assertThat(world.player().simulation().onGround().valid()).isEqualTo(TriState.FALSE);
    }

    @Test
    void theFloorIsGround() {
        move(AT_WALL - 0.1, GROUND, true);

        assertThat(world.player().simulation().onGround().valid()).isEqualTo(TriState.TRUE);
    }

    private void move(double x, double y, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, 8.5));
            move.onGround(onGround);
        });
    }
}
