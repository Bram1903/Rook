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
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// ClientPacketListener.handleRespawn makes a new player, which no block has slowed yet
class RespawnInCobwebTest {

    private static final double AIR_STEP = 0.98 * 0.02; // LivingEntity.travelInAir, forward 0.98

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void theFirstMoveIsNotSlowedByTheCobwebItDiedIn() {
        assertThat(firstMove(AIR_STEP).impossible()).isFalse();
    }

    @Test
    void theFirstMoveIsNoFaster() {
        assertThat(firstMove(AIR_STEP * 2.0).impossible()).isTrue();
    }

    private SimulationResult firstMove(double step) {
        Vector3d inside = Vector3d.of(0.5, 66.0, 0.5);
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.block(0, 66, 0, BlockType.COBWEB);
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(inside));
            world.session().tickEnd();
        }
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.RESPAWN, respawn -> {
                respawn.commonPlayerSpawnInfo(
                        CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
                respawn.dataToKeep(Set.of());
            });
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(inside);
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of());
            });
        });
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(inside);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        world.session()
                .send(
                        Play.Serverbound.MOVE_PLAYER_POS,
                        move -> move.position(Vector3d.of(0.5, inside.y(), 0.5 + step)));
        world.session().tickEnd();
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }
}
