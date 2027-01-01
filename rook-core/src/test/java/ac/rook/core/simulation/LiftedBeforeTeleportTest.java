/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LiftedBeforeTeleportTest {

    private static final double AIR_STEP = 0.98 * 0.02; // Player.getFlyingSpeed
    private static final double GROUND_STEP = 0.98 * 0.1;
    private static final Vector3d ON_BOX = Vector3d.of(3.75, 65.0, 4.5); // and on the stone beside it
    private static final Vector3d BESIDE_BOX = Vector3d.of(3.5, 65.0, 4.5);

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    // ShulkerBoxBlockEntity.moveCollidedEntities, Entity.move upwards ends onGround
    @Test
    void whoALidLiftedWalksAsInTheAirBehindATeleport() {
        standOnBox();
        openLid();
        teleportBeside();
        assertThat(walk(AIR_STEP).impossible()).isFalse();
    }

    @Test
    void whoStandsOnAClosedBoxKeepsItsGround() {
        standOnBox();
        teleportBeside();
        assertThat(walk(GROUND_STEP).impossible()).isFalse();
    }

    @Test
    void whoStandsOnAClosedBoxDoesNotWalkAsInTheAir() {
        standOnBox();
        teleportBeside();
        assertThat(walk(AIR_STEP).impossible()).isTrue();
    }

    private void standOnBox() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.block(3, 64, 4, BlockType.STONE);
            world.block(4, 64, 4, BlockType.SHULKER_BOX);
        });
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(ON_BOX.x(), ON_BOX.y(), ON_BOX.z());
        }
    }

    private void openLid() {
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(new BlockPosition(4, 64, 4));
            event.eventType(1);
            event.eventData(1);
            event.blockType(BlockType.SHULKER_BOX);
        }));
        world.standAt(ON_BOX.x(), ON_BOX.y(), ON_BOX.z());
    }

    private void teleportBeside() {
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(BESIDE_BOX);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        }));
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(BESIDE_BOX);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
    }

    private SimulationResult walk(double step) {
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        world.session()
                .send(
                        Play.Serverbound.MOVE_PLAYER_POS,
                        move -> move.position(Vector3d.of(BESIDE_BOX.x(), BESIDE_BOX.y(), BESIDE_BOX.z() + step)));
        world.session().tickEnd();
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }
}
