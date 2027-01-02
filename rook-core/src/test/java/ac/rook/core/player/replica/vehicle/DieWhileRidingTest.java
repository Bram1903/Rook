/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.tickDeath removes the player in its 20th tick dead, which stops it riding with no packet
class DieWhileRidingTest {

    private static final int HORSE = 7;
    private static final int DEATH_TICKS = 20;

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    @Test
    void theTickCountsFromTheHealthThatCameAheadOfItsPing() {
        ride();
        int[] pings = die();
        world.session().pong(pings[0]);
        entities.tickEnds(1);
        world.session().pong(pings[1]);
        entities.tickEnds(DEATH_TICKS - 2);

        assertThat(riding()).isEqualTo(TriState.UNKNOWN);
        entities.tickEnds(2);
        assertThat(riding()).isEqualTo(TriState.FALSE);
    }

    @Test
    void itRidesOnUntilThen() {
        ride();
        entities.receive(die());
        entities.tickEnds(DEATH_TICKS - 2);

        assertThat(riding()).isEqualTo(TriState.TRUE);
    }

    private void ride() {
        entities.receive(entities.add(HORSE, EntityType.HORSE, 0.5, 64.0, 0.5));
        entities.receive(entities.passengers(HORSE, world.player().user().entityId()));
        assertThat(riding()).isEqualTo(TriState.TRUE);
    }

    private int[] die() {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.SET_HEALTH, health -> {
            health.health(0.0F);
            health.food(20);
        }));
    }

    private TriState riding() {
        return world.player().vehicle().riding();
    }
}
