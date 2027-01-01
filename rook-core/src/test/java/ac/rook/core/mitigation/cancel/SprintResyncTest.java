/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SprintResyncTest {

    private static final double GROUND = 64.0;

    // LivingEntity.travelInAir on stone, with the sprint modifier on the speed of a player
    private static final double FRICTION = 0.6F * 0.91F;
    private static final double SPRINT_SPEED = 0.98F * 0.13000001F;

    private final WorldSession session = new WorldSession(Release.V1_21_11);
    private double z = 0.5;
    private double motion;

    @Test
    void aSprintThatGoesOnIsDueInTheTickBehindTheFlag() {
        start();
        sprint();
        assertThat(due()).isFalse();
        tick(true);
        assertThat(due()).isTrue();
        tick(true);
        assertThat(due()).isTrue();
    }

    @Test
    void oneTheClientEndedIsNot() {
        start();
        sprint();
        tick(true);
        command(PlayerCommand.Action.STOP_SPRINTING);
        tick(false);
        assertThat(due()).isFalse();
    }

    @Test
    void oneVanillaCannotGoOnWithIsNot() {
        start();
        session.confirmed(() -> session.session().sendToClient(Play.Clientbound.SET_HEALTH, health -> {
            health.health(20.0F);
            health.food(4);
        }));
        sprint();
        for (int tick = 0; tick < 5; tick++) {
            tick(true);
            assertThat(due()).isFalse();
        }
    }

    private void start() {
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(8.5, GROUND, z);
    }

    // a start sent twice, as no client does
    private void sprint() {
        session.session()
                .send(
                        Play.Serverbound.PLAYER_INPUT,
                        packet -> packet.input(Input.EMPTY.withForward(true).withSprint(true)));
        command(PlayerCommand.Action.START_SPRINTING);
        command(PlayerCommand.Action.START_SPRINTING);
        tick(true);
    }

    private void command(PlayerCommand.Action action) {
        session.session().send(Play.Serverbound.PLAYER_COMMAND, command -> {
            command.entityId(session.player().user().entityId());
            command.action(action);
        });
    }

    private void tick(boolean forward) {
        motion += forward ? SPRINT_SPEED : 0.0;
        z += motion;
        motion *= FRICTION;
        session.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(8.5, GROUND, z));
            move.onGround(true);
        });
        session.session().tickEnd();
        session.confirmed(() -> {});
    }

    private boolean due() {
        return session.player().packetCancels().sprintResync().due();
    }
}
