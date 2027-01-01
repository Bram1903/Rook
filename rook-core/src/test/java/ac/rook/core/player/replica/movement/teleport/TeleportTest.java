/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.teleport;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TeleportTest {

    private static final Set<Relative> ADDS = EnumSet.of(Relative.DELTA_X, Relative.DELTA_Y, Relative.DELTA_Z);
    private static final Set<Relative> ALL = EnumSet.allOf(Relative.class);

    @Test
    void aTurnBehindATeleportThatStopsThePlayerLeavesItStill() {
        Teleport both = teleport(0.0, ALL, 0).withMotionOf(teleport(0.0, Set.of(), 0));

        assertThat(both).isNotNull();
        assertThat(both.motion()).isEqualTo(Vector3d.of(0.0, 0.0, 0.0));
        assertThat(both.relatives()).doesNotContainAnyElementsOf(ADDS).doesNotContain(Relative.ROTATE_DELTA);
    }

    @Test
    void motionsAddUp() {
        Teleport both = teleport(0.25, ADDS, 0).withMotionOf(teleport(0.5, Set.of(), 0));

        assertThat(both).isNotNull();
        assertThat(both.motion()).isEqualTo(Vector3d.of(0.75, 0.0, 0.0));
        assertThat(both.relatives()).isEmpty();
    }

    @Test
    void twoTurnsStillTurnTheMotionThePlayerHad() {
        Teleport both = teleport(0.0, ALL, 0).withMotionOf(teleport(0.0, ADDS, 0));

        assertThat(both).isNotNull();
        assertThat(both.relatives()).containsAll(ADDS).contains(Relative.ROTATE_DELTA);
    }

    @Test
    void aTurnedMotionAndAKnockbackInBetweenAreNotKnown() {
        assertThat(teleport(0.0, ALL, 0).withMotionOf(teleport(0.5, Set.of(), 0)))
                .isNull();
        assertThat(teleport(0.0, ADDS, 1).withMotionOf(teleport(0.0, Set.of(), 0)))
                .isNull();
    }

    private static Teleport teleport(double motionX, Set<Relative> relatives, long velocitiesBefore) {
        return new Teleport(
                1,
                Vector3d.of(0.0, 0.0, 0.0),
                Vector3d.of(motionX, 0.0, 0.0),
                new Rotation(0.0F, 0.0F),
                relatives,
                velocitiesBefore,
                0L,
                0L,
                false);
    }
}
