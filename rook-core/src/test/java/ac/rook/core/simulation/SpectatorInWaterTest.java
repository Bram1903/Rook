/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.PlaySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// Entity.updateFluidHeightAndDoFluidPushing, a listed spectator that does not fly passes through blocks and not water
class SpectatorInWaterTest {

    private static final double SURFACE = 80.0;
    private static final double INPUT = 0.02 * 0.98; // LivingEntity.travelInWater, LocalPlayer.modifyInput
    private static final double SWIMS_UP = 0.04F; // LivingEntity.jumpInLiquid
    private static final int TICKS = 6;

    private final PlaySession session = new PlaySession(Release.V1_21_11);
    private final WorldSession world = new WorldSession(session);

    @Test
    void itSwimsUp() {
        assertThat(impossible(SURFACE - 6.0, 0.8F, 0.005, SWIMS_UP)).isFalse();
    }

    @Test
    void butNotAboveIt() {
        assertThat(impossible(SURFACE + 6.0, 0.8F, 0.005, SWIMS_UP)).isTrue();
    }

    @Test
    void itFallsAsInAirOnlyAboveIt() {
        assertThat(impossible(SURFACE + 6.0, 0.91F, 0.08, 0.0)).isFalse();
    }

    @Test
    void andNotInIt() {
        assertThat(impossible(SURFACE - 6.0, 0.91F, 0.08, 0.0)).isTrue();
    }

    private boolean impossible(double y, double drag, double gravity, double swimsUp) {
        join(y);
        boolean inAir = swimsUp == 0.0;
        double risen = 0.0;
        double rise = 0.0;
        double moved = 0.0;
        double speed = 0.0;
        boolean impossible = false;
        for (int tick = 0; tick < TICKS; tick++) {
            speed += INPUT;
            moved += speed;
            rise += swimsUp;
            risen += rise;
            move(y + risen, moved);
            impossible |= session.player().simulation().result().impossible();
            speed *= drag;
            rise = inAir ? (rise - gravity) * 0.98F : rise * drag - gravity;
        }
        return impossible;
    }

    private void pool() {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 3; z++) {
                for (int y = (int) SURFACE - 10; y < SURFACE; y++) {
                    world.block(x, y, z, BlockType.WATER);
                }
            }
        }
    }

    private void join(double y) {
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.groundChunk(-1, 0);
            world.groundChunk(0, -1);
            world.groundChunk(-1, -1);
            pool();
            session.sendPlayerInfo(
                    session.player().user().uniqueId(), GameMode.SPECTATOR, Action.ADD_PLAYER, Action.UPDATE_GAME_MODE);
        });
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        Input keys = Input.EMPTY.withForward(true).withJump(true);
        session.send(Play.Serverbound.PLAYER_INPUT, input -> input.input(keys));
        session.tickEnd();
        world.confirmed(() -> session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(Vector3d.of(0.5, y, 0.5));
            teleport.motion(Vector3d.ZERO);
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        }));
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        session.send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, y, 0.5));
            move.rotation(new Rotation(0.0F, 0.0F));
        });
    }

    private void move(double y, double moved) {
        session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(0.5, y, 0.5 + moved)));
        session.tickEnd();
    }
}
