/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.connection;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.entity.EntitySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.function.IntPredicate;

import static org.assertj.core.api.Assertions.assertThat;

class BacktrackTest {

    private static final int TARGET = 7;
    private static final int MINUTE = 1_200;
    private static final int STRETCH = 10; // ticks the target moves one way
    private static final double SPEED = 0.2;
    private static final Map<String, String> NO_PAUSE = Map.of("connection.pause-outbound", "false");

    private final CheckRegistry registry =
            new CheckRegistry(List.of(new RegisteredCheck(Backtrack.INFO, Backtrack::new)));
    private final ViolationLog log = new ViolationLog();
    private final PlaySession session =
            new PlaySession(Release.V26_4, registry, new ConfigHolder(RookConfig.of(registry, NO_PAUSE)), log);
    private final EntitySession entities = new EntitySession(new WorldSession(session), null);
    private final LabelledClient client = new LabelledClient(session);
    private final Queue<Sent> pending = new ArrayDeque<>();
    private double x = 2.0;

    @Test
    void aLatencyThatRisesAsTheTargetRunsAwayFlags() {
        fight(MINUTE, (_, away) -> away ? 5 : 1);

        assertThat(log.lines()).first().isEqualTo("flag Backtrack 1 220 ms when moving away, 50 ms when moving closer");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 4, 20})
    void aSteadyLatencyDoesNot(int latency) {
        fight(5 * MINUTE, (_, _) -> latency);

        assertThat(log.lines()).isEmpty();
    }

    // up to 200 ms of it, whatever the target does
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
    void anUnsteadyOneDoesNot(long seed) {
        Random random = new Random(seed);
        fight(5 * MINUTE, (_, _) -> 1 + random.nextInt(5));

        assertThat(log.lines()).isEmpty();
    }

    @Test
    void aSpikeEveryFewSecondsDoesNot() {
        fight(5 * MINUTE, (tick, _) -> tick % 70 < 8 ? 9 : 2);

        assertThat(log.lines()).isEmpty();
    }

    // each time while the target runs away, and the next fight starts while it does
    @Test
    void aFightThatBreaksOffDoesNot() {
        fight(5 * MINUTE, tick -> tick % (14 * STRETCH) == 7, (_, _) -> 4);

        assertThat(log.lines()).isEmpty();
    }

    private void fight(int ticks, Latency latency) {
        fight(ticks, tick -> tick % STRETCH == 0, latency);
    }

    private void fight(int ticks, IntPredicate attacks, Latency latency) {
        entities.world().receive(entities.add(TARGET, EntityType.PLAYER, x, 64.0, 0.0));
        for (int tick = 0; tick < ticks; tick++) {
            boolean away = tick / STRETCH % 2 == 0;
            x += away ? SPEED : -SPEED;
            pending.add(new Sent(entities.sync(TARGET, x, 64.0, 0.0), tick));
            int behind = latency.ticks(tick, away);
            while (!pending.isEmpty() && pending.peek().tick() + behind <= tick) {
                entities.world().receive(pending.remove().pings());
            }
            if (attacks.test(tick)) {
                client.attack(TARGET);
            }
            entities.world().standAt(0.0, 64.0, 0.0);
        }
    }

    private interface Latency {

        int ticks(int tick, boolean away);
    }

    private record Sent(int[] pings, int tick) {}
}
