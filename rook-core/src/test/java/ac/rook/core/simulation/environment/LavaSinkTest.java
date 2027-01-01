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
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LavaSinkTest {

    private static final double GROUND = 64.0;
    private static final double AT_WALL = 1.0 - (double) 0.3F; // half of Player.STANDING_DIMENSIONS
    private static final double GRAVITY = 0.08;
    private static final double SURFACE = 63.0 + (double) (8.0F / 9.0F); // FlowingFluid.getOwnHeight

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private double y = GROUND;
    private double motion;

    @BeforeEach
    void standBesideAWall() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> world.block(1, 64, 0, BlockType.STONE));
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(AT_WALL, y, 0.5);
        }
        world.confirmed(() -> {
            for (int depth = 50; depth < 64; depth++) {
                world.block(0, depth, 0, BlockType.LAVA);
            }
        });
        motion = -GRAVITY * (double) 0.98F;
        sink();
    }

    @Test
    void whoJumpsAtTheEndSpeedOfTheSinkIsOnTheGroundForATick() {
        for (int tick = 0; tick < 60; tick++) {
            sink();
        }
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withJump(true)));
        stay();

        assertThat(world.player().simulation().result().hasOffset()).isFalse();
        assertThat(world.player().simulation().result().onGround().canBeTrue()).isTrue();
    }

    @Test
    void nobodyStandsOnLavaBesideAWall() {
        stay();

        assertThat(world.player().simulation().result().onGround().isFalse()).isTrue();
    }

    private void sink() {
        double depth = SURFACE - y;
        y += motion;
        motion = depth < 0.0 ? (motion - GRAVITY) * (double) 0.98F : inLava(depth);
        world.confirmed(() -> {});
        move(AT_WALL, false);
    }

    // LivingEntity.travelInLava
    private double inLava(double depth) {
        double slowed = depth > 0.4 ? motion * 0.5 : motion * (double) 0.8F - GRAVITY / 16.0;
        return slowed - GRAVITY / 4.0;
    }

    // far enough sideways to send where it is
    private void stay() {
        world.confirmed(() -> {});
        move(AT_WALL - 0.0003, true);
    }

    private void move(double x, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, 0.5));
            move.onGround(onGround);
        });
        world.session().tickEnd();
    }
}
