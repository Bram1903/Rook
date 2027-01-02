/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.EntitySession;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// TickRateManager.isEntityFrozen, the client ticks no mob of a frozen level, so none gets to where the server sent it
class FrozenEntityTest {

    private static final int COW = 7;
    private static final double FROM = 0.5;
    private static final double TO = 3.5;
    private static final int TICKS = 10;

    private final EntitySession session = new EntitySession(Release.V1_21_11);

    @Test
    void itStaysWhereItWasOnItsWay() {
        sendAway();
        freeze(true);
        session.tickEnds(TICKS);

        assertThat(mayBeAt(FROM)).isTrue();
    }

    @Test
    void itGoesOnAfterwards() {
        sendAway();
        freeze(true);
        session.tickEnds(TICKS);
        freeze(false);
        session.tickEnds(TICKS);

        assertThat(mayBeAt(FROM)).isFalse();
        assertThat(mayBeAt(TO)).isTrue();
    }

    private void sendAway() {
        session.receive(session.add(COW, EntityType.COW, FROM, 64.0, 0.5));
        session.tickEnds(TICKS);
        session.receive(session.sync(COW, TO, 64.0, 0.5));
    }

    private void freeze(boolean frozen) {
        session.world()
                .confirmed(() -> session.world().session().sendToClient(Play.Clientbound.TICKING_STATE, state -> {
                    state.tickRate(20.0F);
                    state.frozen(frozen);
                }));
    }

    private boolean mayBeAt(double x) {
        Box box = session.boundingBox(COW);
        return box.minX() <= x && x <= box.maxX();
    }
}
