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
import ac.rook.protocol.world.entity.movement.Relative;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.sendPosition compares with the last position it sent, which the accept of a teleport does not change
class UnsentGroundTest {

    private static final double GROUND = 64.0;
    private static final double ABOVE_GROUND = 0.0053;
    private static final double WALK_STEP = 0.098; // LivingEntity.travel: forward 0.98 at 0.1 on 0.6

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void aFallBackToTheLastSentPositionEndsOnTheGround() {
        world.confirmed(() -> world.groundChunk(0, 0));
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(0.5, GROUND, 0.5);
        }
        Vector3d above = Vector3d.of(0.5, GROUND + ABOVE_GROUND, 0.5);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(above);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of(Relative.DELTA_X, Relative.DELTA_Y, Relative.DELTA_Z));
        }));
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(above);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.session().tickEnd();

        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        world.standAt(0.5, GROUND, 0.5 + WALK_STEP);

        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        assertThat(result.impossible()).isFalse();
    }
}
