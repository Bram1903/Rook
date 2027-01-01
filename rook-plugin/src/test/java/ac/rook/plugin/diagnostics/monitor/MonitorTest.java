/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.monitor;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MonitorTest {

    @Test
    void theOutermostPartOnAStackIsWhatRuns() {
        assertThat(MonitoredPart.of(stack("java.util.List", "io.netty.Loop"))).isEmpty();
        assertThat(MonitoredPart.of(
                        stack("ac.rook.core.world.Blocks", "ac.rook.core.packet.Listeners", "io.netty.Loop")))
                .contains(MonitoredPart.PACKETS);
        assertThat(MonitoredPart.of(stack(
                        "ac.rook.core.simulation.Engine",
                        "ac.rook.core.check.Checks",
                        "ac.rook.core.packet.Listeners",
                        "io.netty.Loop")))
                .contains(MonitoredPart.CHECKS);
        assertThat(MonitoredPart.of(stack("ac.rook.plugin.staff.alert.AlertProcessor", "org.bukkit.Server")))
                .contains(MonitoredPart.REST);
    }

    @Test
    void aReadingIsTheAverageOfItsSamples() {
        MonitorReading reading = new MonitorReading(Monitor.SPAN, 2, 100, Map.of(MonitoredPart.SIMULATION, 1));

        assertThat(reading.cores(MonitoredPart.CHECKS)).isZero();
        assertThat(reading.cores()).isEqualTo(0.5);
        assertThat(reading.microsPerPlayerTick(reading.cores())).isCloseTo(250, within(0.001));
    }

    @Test
    void nobodyOnlineLeavesNoReading() {
        assertThat(new Measurement().reading(Monitor.SPAN)).isEmpty();
    }

    private static StackTraceElement[] stack(String... types) {
        return Stream.of(types)
                .map(type -> new StackTraceElement(type, "run", null, 1))
                .toArray(StackTraceElement[]::new);
    }
}
