/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.simulation.Everywhere;
import ac.rook.core.simulation.Ticks;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PendingKnockbacksTest {

    @Test
    void aKnockbackOfTheWorldBeforeLeadsNowhereInTheNext() {
        PendingKnockbacks knockback = new PendingKnockbacks();
        Tick hit = Ticks.thrown(Ticks.standing(), Knockback.Kind.SET, 0.4, 0.4, 0.0, TriState.TRUE);
        knockback.tick(hit, new Location().position(8.5, 64.0, 8.5), false);
        Tick respawned = new Tick();
        respawned.spawn().newPlayer(true);

        knockback.tick(respawned, null, false);

        assertThat(knockback.simulate(new Location().position(8.5, 64.0, 8.5), new Everywhere()))
                .isEmpty();
    }

    @Test
    void aKnockbackTheClientFollowedThrowsNobody() {
        PendingKnockbacks knockbacks = new PendingKnockbacks();
        Location at = new Location().position(8.5, 64.0, 8.5);
        Tick hit = Ticks.thrown(Ticks.standing(), Knockback.Kind.SET, 0.4, 0.4, 0.0, TriState.TRUE);
        knockbacks.tick(hit, at, false);

        knockbacks.accepted(Vector3d.of(0.2, 0.3, 0.0), hit.knockbacks().newestCertain());

        assertThat(knockbacks.simulate(at, new Everywhere())).isEmpty();
        assertThat(knockbacks.thrown()).isTrue();
    }
}
