/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.geometry.shape.Box;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class LazyEqualsEagerTest {

    private static final int SEEDS = 10_000;

    @Test
    void bringsAnEntityToRandomTicksAsOneSteppedEveryTick() {
        for (Simulated kind : Simulated.KINDS) {
            for (long seed = 0; seed < SEEDS; seed++) {
                compare(kind, seed);
            }
        }
    }

    private static void compare(Simulated kind, long seed) {
        Random random = new Random(seed);
        Exchange exchange = Exchange.random(random, kind, true);
        List<@Nullable Box> client = kind.client(exchange);
        EntityUpdates eagerUpdates = new EntityUpdates(exchange.startX, 64.0, exchange.startZ);
        EntityUpdates lazyUpdates = new EntityUpdates(exchange.startX, 64.0, exchange.startZ);
        EntityInterpolation eager = kind.rook(exchange, eagerUpdates);
        EntityInterpolation lazy = kind.rook(exchange, lazyUpdates);
        int sent = 0;
        for (long count = 0; count < exchange.counts && count + 1 < client.size(); count++) {
            long tick = count + 1;
            exchange.arriveBy(count);
            while (sent < exchange.updates.size() && exchange.updates.get(sent).count() == count) {
                eager.add(exchange.updates.get(sent).update());
                lazy.add(exchange.updates.get(sent++).update());
            }
            eager.advanceTo(tick);
            if (random.nextInt(5) == 0) {
                lazy.advanceTo(tick);
                Box lazyPosition = lazy.position(new PossiblePosition()).toBox();
                assertThat(lazyPosition)
                        .as("%s seed %d tick %d", kind, seed, tick)
                        .isEqualTo(eager.position(new PossiblePosition()).toBox());
                assertThat(Simulated.contains(lazyPosition, client.get((int) tick)))
                        .as("%s seed %d tick %d", kind, seed, tick)
                        .isTrue();
            }
        }
    }
}
