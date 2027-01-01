/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.simulation.Ticks;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class RunningSetbackTest {

    private static final Vector3d MOTION = Vector3d.of(0.0, -0.5, 0.0);
    private static final long SLOW_TICK = 4 * TickRate.DEFAULT_INTERVAL;

    private final List<SetbackPosition> fall = IntStream.rangeClosed(1, 100)
            .mapToObj(depth -> new SetbackPosition(Vector3d.of(0.5, 200.0 - depth, 0.5), 1.0, depth))
            .toList();
    private final RunningSetback setback = new RunningSetback();

    @Test
    void isOverWithTheLastTeleportTheServerSentWhereItStopsEarly() {
        setback.start(fall, 7, 0);
        teleports(10, false);
        assertThat(setback.running()).isTrue();

        assertThat(setback.end(fall, 3, MOTION)).isTrue();
        teleports(10, true);
        assertThat(setback.running()).isTrue();
        teleports(10, false);

        assertThat(setback.accepted()).isTrue();
        assertThat(setback.fallen()).isEqualTo(3.0);
        assertThat(setback.motion()).isEqualTo(MOTION);
        assertThat(setback.mayStart(0)).isTrue();
    }

    @Test
    void isOverWhereTheServerSendsNone() {
        setback.start(fall, 7, 0);
        setback.end(fall, 0, Vector3d.ZERO);

        teleports(7, false);

        assertThat(setback.running()).isFalse();
        assertThat(setback.fallen()).isZero();
    }

    @Test
    void theEndOfAnOlderOneChangesNothing() {
        setback.start(fall, 0, 0);

        assertThat(setback.end(List.of(fall.getFirst()), 0, Vector3d.ZERO)).isFalse();
        teleports(0, false);

        assertThat(setback.running()).isTrue();
    }

    @Test
    void goesOnToItsLastPlaceOnASlowServer() {
        setback.start(fall, 0, 0);

        for (int sent = 1; sent < fall.size(); sent++) {
            long nanos = sent * SLOW_TICK;
            assertThat(setback.running(nanos)).isTrue();
            setback.teleportSent(sent, nanos);
        }
    }

    private void teleports(long sent, boolean pending) {
        Tick tick = Ticks.standing();
        tick.teleports().sent(sent);
        tick.teleports().positionPending(pending);
        setback.update(tick);
    }
}
