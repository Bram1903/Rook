/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.movement.Relative;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// ClientPacketListener.handleTeleportEntity moves the player itself to where its removed vehicle went, and sends it at
// once
class VehicleTeleportedAwayTest {

    private static final int HORSE = 7;
    private static final double SEAT = 64.84375; // EntityType.HORSE, passengerAttachments
    private static final double AWAY = 1000.5;
    private static final Rotation LOOKING = new Rotation(0.0F, 10.0F);

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    @Test
    void thePlayerGoesOnFromThere() {
        ride();
        teleportAway();
        assertThat(fallAt(AWAY).hasOffset()).isFalse();
    }

    @Test
    void butNotFromElsewhere() {
        ride();
        teleportAway();
        assertThat(fallAt(AWAY + 2.0).hasOffset()).isTrue();
    }

    private void ride() {
        entities.receive(entities.add(HORSE, EntityType.HORSE, 0.5, 64.0, 0.5));
        world.standAt(0.5, 64.0, 2.5);
        entities.receive(entities.passengers(HORSE, world.player().user().entityId()));
        for (int tick = 0; tick < 3; tick++) {
            world.session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(LOOKING));
            world.session().tickEnd();
        }
    }

    // the server moves the rider as well, whose client leaves it on the seat until the horse is gone
    private void teleportAway() {
        int[] pings = world.serverTick(() -> {
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(Vector3d.of(AWAY, 80.0, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of(Relative.YAW, Relative.PITCH));
            });
            world.session()
                    .sendToClient(Play.Clientbound.REMOVE_ENTITIES, remove -> remove.entityIds(IntList.of(HORSE)));
            world.session().sendToClient(Play.Clientbound.TELEPORT_ENTITY, teleport -> {
                teleport.entityId(HORSE);
                teleport.position(Vector3d.of(AWAY, 80.0, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of(Relative.YAW, Relative.PITCH));
            });
        });
        world.session().pong(pings[0]);
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        place(Vector3d.of(0.5, SEAT, 0.5));
        place(Vector3d.of(AWAY, 80.0, 0.5));
        world.session().pong(pings[1]);
    }

    private void place(Vector3d position) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(position);
            move.rotation(LOOKING);
        });
    }

    private SimulationResult fallAt(double x) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, 80.0 - Ticks.FALL_FROM_REST, 0.5));
        });
        world.session().tickEnd();
        return world.player().simulation().result();
    }
}
