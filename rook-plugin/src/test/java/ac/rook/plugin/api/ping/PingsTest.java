/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.ping;

import ac.rook.api.ping.RookPings;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PingsTest {

    private final ApiSession session = new ApiSession();
    private final RookPings pings = session.api().pings();
    private final TestPlugin plugin = new TestPlugin("Example");

    @Test
    void aReservedRangeIsLeftToItsPlugin() {
        int lowest = pings.minId();
        int highest = pings.maxId();

        pings.reserve(plugin.plugin(), lowest, highest);

        assertThat(pings.maxId() < lowest || pings.minId() > highest).isTrue();
    }

    @Test
    void throwsForARangeTheWrongWayAround() {
        assertThatIllegalArgumentException().isThrownBy(() -> pings.reserve(plugin.plugin(), 2, 1));
    }
}
