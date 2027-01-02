/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.aiStep moves a player who flies by its keys on a vehicle too, and it gets off with that motion
class DismountInFlightTest {

    private static final int HORSE = 7;
    private static final double Y = 80.0;
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);
    private static final double DOWN = 0.05F * 3.0F; // LocalPlayer.aiStep, the sneak key
    private static final double FALL = (0.08 + DOWN) * 0.98F; // LivingEntity.travel, for the rider as well

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    @Test
    void whoFliesGetsOffDownwardWithTheSneakKey() {
        ride(true);
        assertThat(getOff()).isFalse();
    }

    @Test
    void whoMayNotFlyOnlyFalls() {
        ride(false);
        assertThat(getOff()).isTrue();
    }

    private void ride(boolean flies) {
        world.standAt(0.5, 64.0, 2.5);
        if (flies) {
            world.confirmed(() -> world.session().sendToClient(Play.Clientbound.PLAYER_ABILITIES, abilities -> {
                abilities.canFly(true);
                abilities.flyingSpeed(0.05F);
                abilities.walkingSpeed(0.1F);
            }));
            world.session().send(Play.Serverbound.PLAYER_ABILITIES, abilities -> abilities.flying(true));
        }
        entities.receive(entities.add(HORSE, EntityType.HORSE, 0.5, Y, 0.5));
        entities.receive(entities.passengers(HORSE, world.player().user().entityId()));
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withShift(true)));
        world.session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(LOOKING));
        world.session().tickEnd();
    }

    private boolean getOff() {
        int[] pings = world.serverTick(() -> {
            world.session().sendToClient(Play.Clientbound.SET_PASSENGERS, packet -> {
                packet.vehicle(HORSE);
                packet.passengers(IntList.of());
            });
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(Vector3d.of(0.5, Y, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(LOOKING);
                teleport.relatives(Set.of());
            });
        });
        world.session().pong(pings[0]);
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        move(Y);
        world.session().pong(pings[1]);
        move(Y - FALL - DOWN);
        world.session().tickEnd();
        return world.player().simulation().result().hasOffset();
    }

    private void move(double y) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, y, 0.5));
            move.rotation(LOOKING);
        });
    }
}
