/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment;

import ac.rook.core.simulation.Ticks;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// ClientPacketListener.handleMovePlayer leaves Entity.onGround as it was, so a player that stood may jump in the air
class PendingTeleportTest {

    private static final double GROUND = 64.0;
    private static final double IN_AIR = 70.0;
    private static final double[] RISE = {0.42, 0.7532, 1.0013};

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @BeforeEach
    void stand() {
        world.confirmed(() -> world.groundChunk(0, 0));
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(0.5, GROUND, 0.5);
        }
    }

    @Test
    void whoStoodMayJumpWhereItLeadsTo() {
        int[] pings = teleport();
        world.session().tickEnd();
        accept(pings);
        jump();

        assertThat(world.player().simulation().result().hasOffset()).isFalse();
    }

    @Test
    void whoSentTheGroundInTheAirMayNotJump() {
        rise();
        int[] pings = teleport();
        move(GROUND + 1.1662, true);
        accept(pings);
        jump();

        assertThat(world.player().simulation().result().hasOffset()).isTrue();
    }

    @Test
    void whoCannotHaveReachedTheGroundMayNotJump() {
        rise();
        int[] pings = teleport();
        move(GROUND, true);
        accept(pings);
        jump();

        assertThat(world.player().simulation().result().hasOffset()).isTrue();
    }

    @Test
    void whoSentTheGroundInTheTickOfTheAcceptMayNotJump() {
        rise();
        int[] pings = teleport();
        send(GROUND, true);
        accept(pings);
        world.session().tickEnd();
        jump();

        assertThat(world.player().simulation().result().hasOffset()).isTrue();
    }

    private void rise() {
        for (double height : RISE) {
            world.confirmed(() -> {});
            move(GROUND + height, false);
        }
    }

    private int[] teleport() {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(Vector3d.of(0.5, IN_AIR, 0.5));
            teleport.motion(Vector3d.ZERO);
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        }));
    }

    private void accept(int[] pings) {
        world.session().pong(pings[0]);
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, IN_AIR, 0.5));
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.session().pong(pings[1]);
    }

    private void jump() {
        world.confirmed(() -> {});
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withJump(true)));
        move(IN_AIR + Ticks.JUMP, false);
    }

    private void move(double y, boolean onGround) {
        send(y, onGround);
        world.session().tickEnd();
    }

    private void send(double y, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, y, 0.5));
            move.onGround(onGround);
        });
    }
}
