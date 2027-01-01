/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.flight;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OwnWindChargeTest {

    private static final int CHARGE = 9;
    private static final double OWNER = 0.5;
    private static final double HIT = OWNER + 0.3 + 0.3; // the box of the owner and ProjectileUtil's margin

    private final EntitySession entities = new EntitySession(Release.V1_21_11);

    @Test
    void stopsOnTheOwnerItLeft() {
        WorldSession world = entities.world();
        world.confirmed(() -> world.block(4, 65, 0, BlockType.STONE)); // where it goes from there is not known
        fly(0.1, 0.12, 1);
        world.receive(entities.sync(CHARGE, OWNER + 4.0, 65.0, OWNER));
        world.session().tickEnd();
        world.receive(entities.sync(CHARGE, OWNER + 0.95, 65.0, OWNER));
        world.receive(entities.motion(CHARGE, -0.12, 0.0, 0.0));
        world.session().tickEnd();
        world.session().tickEnd();
        world.session().tickEnd();
        assertThat(position().minX()).isLessThanOrEqualTo(HIT);
        assertThat(position().maxX()).isGreaterThanOrEqualTo(HIT);
    }

    @Test
    void stopsOnTheBareBoxOfTheOwnerWhileNew() {
        WorldSession world = entities.world();
        world.confirmed(() -> world.block(4, 65, 0, BlockType.STONE));
        fly(0.1, 0.12, 1);
        world.receive(entities.sync(CHARGE, OWNER + 4.0, 65.0, OWNER));
        world.session().tickEnd();
        world.receive(entities.sync(CHARGE, OWNER + 0.4, 65.0, OWNER));
        world.receive(entities.motion(CHARGE, -0.12, 0.0, 0.0));
        world.session().tickEnd();
        assertThat(position().minX()).isLessThanOrEqualTo(OWNER + 0.3);
        assertThat(position().maxX()).isGreaterThanOrEqualTo(OWNER + 0.3);
    }

    @Test
    void fliesOnAwayFromTheOwnerItLeft() {
        WorldSession world = entities.world();
        world.confirmed(() -> world.block(4, 65, 0, BlockType.STONE));
        fly(0.1, 0.12, 1);
        world.receive(entities.sync(CHARGE, OWNER + 4.0, 65.0, OWNER));
        world.session().tickEnd();
        world.receive(entities.sync(CHARGE, OWNER + 0.1, 65.0, OWNER));
        world.receive(entities.motion(CHARGE, 0.12, 0.0, 0.0));
        world.session().tickEnd();
        assertThat(position().minX()).isEqualTo(position().maxX());
        assertThat(position().minX()).isGreaterThan(OWNER + 0.2);
    }

    @Test
    void fliesOnFromWithinTheOwnerItNeverLeft() {
        fly(0.1, 0.12, 3);
        assertThat(position().minX()).isEqualTo(position().maxX());
        assertThat(position().minX()).isGreaterThan(OWNER + 0.1);
    }

    private void fly(double from, double motion, int ticks) {
        WorldSession world = entities.world();
        world.standAt(OWNER, 64.0, OWNER);
        int owner = world.player().user().entityId();
        world.receive(entities.thrown(CHARGE, EntityType.WIND_CHARGE, owner, OWNER + from, 65.0, OWNER, motion));
        for (int tick = 0; tick < ticks; tick++) {
            world.session().tickEnd();
        }
    }

    private Box position() {
        return entities.entity(CHARGE).currentPosition();
    }
}
