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
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.aiStep crouches only where the pose fits, also for a listed spectator that falls through the ground
class SpectatorSneakTest {

    private static final double GROUND = 64.0;
    private static final double INPUT = 0.02 * 0.98; // Player.getFlyingSpeed, LocalPlayer.modifyInput
    private static final double SNEAKING = 0.3;
    private static final int TICKS = 6;

    private final PlaySession session = new PlaySession(Release.V1_21_11);
    private final WorldSession world = new WorldSession(session);

    @Test
    void sneakingInABlockDoesNotSlow() {
        assertThat(impossible(GROUND - 1.0, INPUT)).isFalse();
    }

    @Test
    void sneakingAboveTheGroundDoes() {
        assertThat(impossible(GROUND + 10.0, INPUT * SNEAKING)).isFalse();
    }

    @Test
    void noSlowdownAboveTheGroundIsImpossible() {
        assertThat(impossible(GROUND + 10.0, INPUT)).isTrue();
    }

    private boolean impossible(double y, double input) {
        join(y);
        double fallen = 0.0;
        double fall = 0.0;
        double moved = 0.0;
        double speed = 0.0;
        boolean impossible = false;
        for (int tick = 0; tick < TICKS; tick++) {
            speed += input;
            moved += speed;
            fallen += fall;
            move(y - fallen, moved);
            impossible |= session.player().simulation().result().impossible();
            speed *= 0.91;
            fall = (fall + 0.08) * 0.98;
        }
        return impossible;
    }

    private void join(double y) {
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.groundChunk(-1, 0);
            session.sendPlayerInfo(
                    session.player().user().uniqueId(), GameMode.SPECTATOR, Action.ADD_PLAYER, Action.UPDATE_GAME_MODE);
        });
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        Input keys = Input.EMPTY.withForward(true).withShift(true);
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
