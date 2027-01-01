/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.Relative;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// a pearl lands on a player that was thrown down: the teleport keeps the motion of the knockback, and gravity adds to
// it
class KnockbackFallTest {

    private static final double START = 90.0;
    private static final double THROWN = -1.2;
    private static final double NEXT = (THROWN - 0.08) * 0.98F; // LivingEntity.travelInAir

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void aTeleportBehindAKnockbackDownKeepsFallingFaster() {
        assertThat(fall(NEXT).impossible()).isFalse();
    }

    @Test
    void butNoFasterThanGravityPulls() {
        assertThat(fall(NEXT - 0.1).impossible()).isTrue();
    }

    private SimulationResult fall(double next) {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        move(START);
        move(START);
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
                packet.entityId(world.player().user().entityId());
                packet.motion(Vector3d.of(0.0, THROWN, 0.0));
            });
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(Vector3d.of(0.5, START, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of(
                        Relative.DELTA_X,
                        Relative.DELTA_Y,
                        Relative.DELTA_Z,
                        Relative.ROTATE_DELTA,
                        Relative.YAW,
                        Relative.PITCH));
            });
        });
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, START, 0.5));
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        move(START + THROWN);
        move(START + THROWN + next);
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }

    private void move(double y) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(0.5, y, 0.5)));
        world.session().tickEnd();
    }
}
