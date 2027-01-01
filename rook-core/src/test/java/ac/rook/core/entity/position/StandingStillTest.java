/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.EntitySession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StandingStillTest {

    private static final int COW = 7;
    private static final int BOAT = 8;

    @Test
    void restsNoMoreOnceTheLevelIsFrozen() {
        EntitySession session = withCowAtRest();
        session.world()
                .confirmed(() -> session.world().session().sendToClient(Play.Clientbound.TICKING_STATE, state -> {
                    state.tickRate(20.0F);
                    state.frozen(true);
                }));
        assertThat(rests(session)).isFalse();
    }

    @Test
    void restsNoMoreOnceItGotOffABoat() {
        EntitySession session = withCowAtRest();
        session.receive(session.add(BOAT, EntityType.OAK_BOAT, 0.5, 64.0, 2.5));
        session.receive(session.passengers(BOAT, COW));
        session.receive(session.passengers(BOAT));
        assertThat(rests(session)).isFalse();
    }

    private static EntitySession withCowAtRest() {
        EntitySession session = new EntitySession(Release.V1_21_11);
        session.receive(session.add(COW, EntityType.COW, 0.5, 64.0, 0.5));
        assertThat(rests(session)).isTrue();
        return session;
    }

    private static boolean rests(EntitySession session) {
        boolean rests = false;
        for (int tick = 0; tick < 10; tick++) {
            session.tickEnds(1);
            EntityPosition position = session.entity(COW).position();
            rests = position.standing().bounds() != null && position.standing().standsStill();
        }
        return rests;
    }
}
