/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StepOnPistonTest {

    private static final int FLOOR = 64;
    private static final BlockPosition PISTON = new BlockPosition(4, FLOOR, 4);
    private static final double ON_SLAB = FLOOR + 0.5;
    private static final double ON_PISTON = FLOOR + 1.0;
    private static final double X = 5.5;
    private static final double Z = 5.0;
    private static final double PULLED_X = X - 0.51; // PistonMovingBlockEntity.moveCollidedEntities
    private static final int RETRACT = 1; // PistonBaseBlock.triggerEvent, b0
    private static final int LANDING_TICKS = 3; // PistonMovingBlockEntity.tick

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    // Entity.collide in the move of a push
    @Test
    void aRetractingPistonPullsThePlayerOntoItself() {
        standBesidePiston();
        retract();

        assertThat(stepOntoPiston().hasOffset()).isFalse();
    }

    // PistonMovingBlockEntity.tick, which pulls in the ticks of the client, however late the packets come
    @Test
    void oneThatLandedOnTheServerStillPullsOnTheClient() {
        standBesidePiston();
        List<int[]> late = new ArrayList<>();
        late.add(world.serverTick(this::sendRetract));
        for (int tick = 0; tick < LANDING_TICKS; tick++) {
            late.add(world.serverTick(() -> {}));
        }
        late.forEach(world::receive);
        world.standAt(X, ON_SLAB, Z);

        assertThat(stepOntoPiston().hasOffset()).isFalse();
    }

    @Test
    void nothingPullsThePlayerWithoutIt() {
        standBesidePiston();

        assertThat(stepOntoPiston().hasOffset()).isTrue();
    }

    private void standBesidePiston() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.BLOCK_UPDATE, update -> {
                update.position(PISTON);
                update.blockState(
                        world.chunks().state(BlockType.STICKY_PISTON).with(BlockProperty.FACING, Direction.EAST));
            });
            world.block(5, FLOOR, 5, BlockType.SMOOTH_STONE_SLAB);
        });
        world.standAt(X, ON_SLAB, Z);
        world.standAt(X, ON_SLAB, Z);
    }

    private void retract() {
        world.confirmed(this::sendRetract);
        world.standAt(X, ON_SLAB, Z);
    }

    private void sendRetract() {
        world.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(PISTON);
            event.eventType(RETRACT);
            event.eventData(Direction.EAST.ordinal());
            event.blockType(BlockType.STICKY_PISTON);
        });
    }

    private SimulationResult stepOntoPiston() {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(PULLED_X, ON_PISTON, Z));
            move.onGround(false);
        });
        world.session().tickEnd();
        return world.player().simulation().result();
    }
}
