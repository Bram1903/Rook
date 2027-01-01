/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.result.SprintConditions;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.aiStep looks at the held keys to stop a sprint, and LivingEntity.aiStep then moves a dead player nowhere
class DeathSprintTest {

    private static final double SPRINT_STEP = 0.98 * 0.13; // LivingEntity.travelInAir on stone, forward 0.98
    private static final double FRICTION = 0.6 * 0.91;
    private static final Input SPRINT = Input.EMPTY.withForward(true).withSprint(true);

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private double z = 0.5;

    @Test
    void aSprintGoesOnWhileForwardIsHeld() {
        assertThat(stopsAsItDies(SPRINT)).isFalse();
    }

    @Test
    void itStopsAsForwardIsReleased() {
        assertThat(stopsAsItDies(Input.EMPTY)).isTrue();
    }

    private boolean stopsAsItDies(Input held) {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move(0.0);
        }
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(SPRINT));
        world.session().send(Play.Serverbound.PLAYER_COMMAND, command -> {
            command.entityId(world.player().user().entityId());
            command.action(PlayerCommand.Action.START_SPRINTING);
        });
        move(SPRINT_STEP);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.SET_HEALTH, health -> {
            health.health(0.0F);
            health.food(20);
        }));
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(held));
        move(SPRINT_STEP * FRICTION);
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        assertThat(result.impossible()).isFalse();
        return SprintConditions.stops(world.player());
    }

    private void move(double step) {
        z += step;
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, 64.0, z));
            move.onGround(true);
        });
        world.session().tickEnd();
    }
}
