/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EdgeJumpTest {

    private static final double GROUND = 64.0;

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @BeforeEach
    void standBesideAHole() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.block(4, 63, 9, BlockType.AIR);
            for (int x = 2; x <= 5; x++) {
                world.block(x, 63, 10, BlockType.AIR);
            }
        });
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(4.711, GROUND, 10.183);
        }
        move(4.463, GROUND, 10.258, true);
    }

    // Entity.collide steps up by nothing onto the block across the hole, and LivingEntity.aiStep jumps from any
    // onGround
    @Test
    void jumpsWhereAStepEndedInTheAir() {
        move(4.2, GROUND, 10.306, true);
        move(3.73, GROUND + 0.42, 10.351, false);

        assertThat(mayPushOff()).isTrue();
    }

    @Test
    void jumpsNoTickLater() {
        move(4.2, GROUND, 10.306, true);
        move(3.95, GROUND, 10.35, true);
        move(3.48, GROUND + 0.42, 10.4, false);

        assertThat(mayPushOff()).isFalse();
    }

    private void move(double x, double y, double z, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, z));
            move.onGround(onGround);
        });
        world.session().tickEnd();
    }

    private boolean mayPushOff() {
        return world.player().simulation().result().tick().mayPushOff();
    }
}
