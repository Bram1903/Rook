/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// LivingEntity.travelRidden stops a mount that another player drives
class DriverChangeTest {

    private static final int CAMEL = 7;
    private static final int OTHER = 8;
    private static final double STEP = 0.98 * 0.09F; // Camel.getRiddenSpeed
    private static final double FRICTION = 0.6F * 0.91F;

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();
    private double z = 0.5;
    private double speed;

    @Test
    void theCamelStartsAgainFromRest() {
        ride();
        entities.receive(entities.passengers(CAMEL, OTHER, own()));
        rotate();
        world.session().tickEnd();
        entities.receive(entities.passengers(CAMEL, own()));
        speed = 0.0;
        assertThat(drive()).isFalse();
    }

    @Test
    void itDoesNotStopUnderTheSameDriver() {
        ride();
        speed = 0.0;
        assertThat(drive()).isTrue();
    }

    private void ride() {
        entities.receive(entities.add(CAMEL, EntityType.CAMEL, 0.5, 64.0, z, new Rotation(0.0F, 0.0F)));
        entities.receive(entities.add(OTHER, EntityType.PLAYER, 3.5, 64.0, 0.5));
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.SET_EQUIPMENT, equipment -> {
            equipment.entityId(CAMEL);
            equipment.item(EquipmentSlot.SADDLE, world.player().user().data().itemStack(ItemType.SADDLE, 1));
        }));
        world.standAt(0.5, 64.0, 2.5);
        entities.receive(entities.passengers(CAMEL, own()));
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        for (int tick = 0; tick < 12; tick++) {
            assertThat(drive()).isFalse();
        }
    }

    private boolean drive() {
        speed = speed * FRICTION + STEP;
        z += speed;
        rotate();
        world.session().send(Play.Serverbound.MOVE_VEHICLE, move -> {
            move.position(Vector3d.of(0.5, 64.0, z));
            move.rotation(new Rotation(0.0F, 0.0F));
            move.onGround(true);
        });
        world.session().tickEnd();
        return world.player().simulation().result().hasOffset();
    }

    private void rotate() {
        world.session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(0.0F, 0.0F)));
    }

    private int own() {
        return world.player().user().entityId();
    }
}
