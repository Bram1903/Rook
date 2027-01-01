/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// EntityCulling before 1.12.0 leaves a wind charge out of view at a place it flew through, see CulledPath
class CulledWindChargeTest {

    private static final float SOUTH = 0.0F;
    private static final int THROWER = 40;
    private static final double AHEAD = 2.5;
    private static final double MOTION = 5.0;
    private static final int TICKS = 2;
    private static final double EYE = 65.62;

    private final AttackSession session = new AttackSession(Release.V1_21_11);

    @Test
    void isHitWhereItWasThrown() {
        assertThat(hitAfter(EntityType.WIND_CHARGE, 0.0).missed()).isFalse();
    }

    @Test
    void isHitWhereItFlewThrough() {
        assertThat(hitAfter(EntityType.WIND_CHARGE, -5.0).missed()).isFalse();
    }

    @Test
    void isNotHitBetweenTwoTicks() {
        assertThat(hitAfter(EntityType.WIND_CHARGE, -2.5).missed()).isTrue();
    }

    @Test
    void isNotHitBeforeItGetsThere() {
        assertThat(hitAfter(EntityType.WIND_CHARGE, -15.0).missed()).isTrue();
    }

    @Test
    void isNotHitWhereItWasBeforeTheServerPlacedIt() {
        fly(EntityType.WIND_CHARGE, 0.0);
        session.world().receive(session.entities().sync(AttackSession.TARGET, 10.0, EYE, AHEAD));
        session.session().tickEnd();
        assertThat(session.attackLooking(SOUTH).missed()).isTrue();
    }

    @Test
    void aFireballIsOnlyHitWhereItIs() {
        assertThat(hitAfter(EntityType.FIREBALL, 0.0).missed()).isTrue();
    }

    private EntityHit hitAfter(EntityType type, double from) {
        fly(type, from);
        return session.attackLooking(SOUTH);
    }

    private void fly(EntityType type, double from) {
        session.world()
                .receive(session.entities().thrown(AttackSession.TARGET, type, THROWER, from, EYE, AHEAD, MOTION));
        for (int tick = 0; tick < TICKS; tick++) {
            session.standAt(0.0, 64.0, 0.0);
        }
    }
}
