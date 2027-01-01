/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.monitor;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

final class Measurement {

    private final Map<MonitoredPart, Integer> busy = new EnumMap<>(MonitoredPart.class);
    private int samples;
    private long players;

    void sample(int online, Iterable<Thread> threads) {
        samples++;
        players += online;
        for (Thread thread : threads) {
            part(thread).ifPresent(part -> busy.merge(part, 1, Integer::sum));
        }
    }

    Optional<MonitorReading> reading(Duration measured) {
        return samples == 0
                ? Optional.empty()
                : Optional.of(new MonitorReading(measured, samples, (double) players / samples, busy));
    }

    // a waiting thread uses no CPU
    private static Optional<MonitoredPart> part(Thread thread) {
        return thread.getState() == Thread.State.RUNNABLE ? MonitoredPart.of(thread.getStackTrace()) : Optional.empty();
    }
}
