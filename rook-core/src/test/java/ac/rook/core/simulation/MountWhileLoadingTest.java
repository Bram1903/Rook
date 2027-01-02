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
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.animal.equine.AbstractHorse;
import ac.rook.protocol.world.entity.data.field.animal.equine.HorseFlag;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.tick waits for the level to load and sends nothing, but ClientLevel.tickEntities already moves the mount
class MountWhileLoadingTest {

    private static final int MOUNT = 7;
    private static final int TICKS = 20;
    private static final int HELD_SLOT = 36;
    private static final double PIG_SPEED = 0.25 * 0.225; // Pig.getRiddenSpeed
    private static final double GROUND_DRAG = 0.6F * 0.91F; // LivingEntity.travelInAir
    private static final double BOAT_GRAVITY = 0.04; // AbstractBoat.getDefaultGravity
    private static final Rotation AHEAD = new Rotation(0.0F, 0.0F);

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    @Test
    void aPigWalksOn() {
        assertThat(hasOffset(EntityType.PIG, 64.0, 64.0, walked())).isFalse();
    }

    @Test
    void butNotFasterThanItWalks() {
        assertThat(hasOffset(EntityType.PIG, 64.0, 64.0, 4.0 * walked())).isTrue();
    }

    @Test
    void aBoatFallsOn() {
        double fallen = BOAT_GRAVITY * TICKS * (TICKS + 1) / 2.0;
        assertThat(hasOffset(EntityType.OAK_BOAT, 80.0, 80.0 - fallen, 0.0)).isFalse();
    }

    @Test
    void aHorseWaitsForAKey() {
        assertThat(hasOffset(EntityType.HORSE, 64.0, 64.0, walked())).isTrue();
    }

    private static double walked() {
        double speed = 0.0;
        double walked = 0.0;
        for (int tick = 0; tick < TICKS; tick++) {
            speed = speed * GROUND_DRAG + PIG_SPEED;
            walked += speed;
        }
        return walked;
    }

    private boolean hasOffset(EntityType mount, double fromY, double toY, double walked) {
        ride(mount, fromY);
        for (int tick = 1; tick < TICKS; tick++) {
            world.session().tickEnd();
        }
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        world.session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(AHEAD));
        entities.moveVehicle(0.5, toY, 0.5 + walked, 0.0F);
        world.session().tickEnd();
        assertThat(world.player().simulation().result().mover().vehicle()).isTrue();
        return world.player().simulation().result().hasOffset();
    }

    private void ride(EntityType mount, double y) {
        world.receive(entities.add(MOUNT, mount, 0.5, y, 0.5, AHEAD));
        if (mount.equals(EntityType.HORSE)) {
            world.receive(entities.data(MOUNT, mount, data -> data.set(AbstractHorse.FLAGS, Set.of(HorseFlag.TAME))));
        }
        if (!mount.equals(EntityType.OAK_BOAT)) {
            world.confirmed(() -> world.session().sendToClient(Play.Clientbound.SET_EQUIPMENT, equipment -> {
                equipment.entityId(MOUNT);
                equipment.item(EquipmentSlot.SADDLE, item(ItemType.SADDLE));
            }));
        }
        world.confirmed(() -> world.setSlot(0, HELD_SLOT, item(ItemType.CARROT_ON_A_STICK)));
        world.receive(entities.passengers(MOUNT, world.player().user().entityId()));
    }

    private ItemStack item(ItemType type) {
        return world.player().user().data().itemStack(type, 1);
    }
}
