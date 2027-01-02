/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.math.MutableBox;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EntityContactTest {

    private static final int BOAT = 1;
    private static final int OTHER = 2;
    private static final MutableBox TOUCHING = MutableBox.of(-0.3, 64.0, -0.3, 0.3, 65.8, 0.3);

    @Test
    void minecartsAndParrotsStopABoatButPushNoPlayer() {
        for (EntityType type : List.of(EntityType.MINECART, EntityType.PARROT)) {
            assertContact(type, true);
        }
    }

    @Test
    void batsAndArmorStandsStopNoBoat() {
        for (EntityType type : List.of(EntityType.BAT, EntityType.ARMOR_STAND)) {
            assertContact(type, false);
        }
    }

    private static void assertContact(EntityType type, boolean stopsBoat) {
        for (Release release : List.of(Release.V1_21_4, Release.V1_21_11, Release.V26_4)) {
            EntitySession session = new EntitySession(release);
            session.receive(session.add(BOAT, EntityType.OAK_BOAT, 8.0, 64.0, 8.0));
            session.receive(session.add(OTHER, type, 0.0, 64.0, 0.0));
            Entities entities = session.world().player().entities();
            EntityPush push = new EntityPush();
            entities.pushOn(TOUCHING, null, null, push);

            assertThat(entities.mayCollideBoat(TOUCHING, entities.entity(BOAT)))
                    .as("%s stops a boat on %s", type, release)
                    .isEqualTo(stopsBoat);
            assertThat(push.isZero())
                    .as("%s pushes no player on %s", type, release)
                    .isTrue();
        }
    }
}
