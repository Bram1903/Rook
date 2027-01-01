/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.limit;

import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import ac.rook.api.limit.event.RookLimitEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LimitEventTest {

    private final ApiSession session = new ApiSession();

    @Test
    void aLimitAnotherPluginCancelsIsNotAppliedAndAlertsNobody() {
        List<RookLimitEvent> heard = new ArrayList<>();
        session.api().events().subscribe(new TestPlugin("Watcher").plugin(), RookLimitEvent.class, event -> {
            heard.add(event);
            event.cancelled(true);
        });
        session.join();

        assertThat(session.limitAHit()).isFalse();

        assertThat(heard).singleElement().satisfies(event -> {
            assertThat(event.limit()).isEqualTo(RookLimit.LAG_SPIKE);
            assertThat(event.action()).isEqualTo(RookLimitAction.ATTACK);
        });
        assertThat(session.sentConnections()).isEmpty();
    }
}
