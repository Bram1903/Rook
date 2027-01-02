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
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// ClientPacketListener.handleRespawn makes a new player. The one before may send its first move between the two pings
class SecondRespawnTest {

    private static final double STEP = 0.98 * 0.1; // LivingEntity.travel, forward 0.98
    private static final double FRICTION = 0.6F * 0.91F;
    private static final double REST = 0.003; // LivingEntity.aiStep
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private double z = 0.5;
    private double speed;

    @Test
    void thePlayerWalksOffAgainInTheSecondLevel() {
        world.receive(respawn(1, Dimension.THE_NETHER));
        int[] pings = respawn(2, Dimension.OVERWORLD);
        world.session().pong(pings[0]);
        spawn(1);
        move();
        world.session().pong(pings[1]);
        spawn(2);
        for (int tick = 0; tick < 3; tick++) {
            move();
        }
        walk(true, 5);
        walk(false, 15);
        walk(true, 5);
    }

    private void walk(boolean forward, int ticks) {
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(forward)));
        for (int tick = 0; tick < ticks; tick++) {
            speed *= FRICTION;
            speed = (speed < REST ? 0.0 : speed) + (forward ? STEP : 0.0);
            if (speed == 0.0) {
                world.session().tickEnd(); // LocalPlayer.sendPosition, which sends nothing of one that does not move
                continue;
            }
            z += speed;
            move();
            SimulationResult result = world.player().simulation().result();
            assertThat(result.checked()).isTrue();
            assertThat(result.hasOffset()).isFalse();
        }
    }

    private int[] respawn(int teleportId, Dimension dimension) {
        return world.serverTick(() -> {
            world.session().sendToClient(Play.Clientbound.RESPAWN, respawn -> {
                respawn.commonPlayerSpawnInfo(
                        CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(dimension));
                respawn.dataToKeep(Set.of());
            });
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(teleportId);
                teleport.position(Vector3d.of(0.5, 64.0, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(LOOKING);
                teleport.relatives(Set.of());
            });
            world.groundChunk(0, 0);
        });
    }

    private void spawn(int teleportId) {
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(teleportId));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, 64.0, 0.5));
            move.rotation(LOOKING);
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
    }

    private void move() {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, 64.0, z));
            move.onGround(true);
        });
        world.session().tickEnd();
    }
}
