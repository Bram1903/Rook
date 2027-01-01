/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.monitor;

import ac.rook.core.player.client.tick.rate.TickRate;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Stream;

// busy is how many threads were in each part, over all samples together
public record MonitorReading(Duration measured, int samples, double players, Map<MonitoredPart, Integer> busy) {

    private static final double MICROS_PER_SECOND = 1_000_000;

    public double cores(MonitoredPart part) {
        return (double) busy.getOrDefault(part, 0) / samples;
    }

    public double cores() {
        return Stream.of(MonitoredPart.values()).mapToDouble(this::cores).sum();
    }

    public double microsPerPlayerTick(double cores) {
        return cores * MICROS_PER_SECOND / (players * TickRate.TICKS_PER_SECOND);
    }
}
