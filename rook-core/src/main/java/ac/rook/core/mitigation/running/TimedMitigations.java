/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.running;

import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationType;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLongArray;

public final class TimedMitigations {

    private static final Mitigation[] MITIGATIONS = Mitigation.values();
    private static final long NEVER = Long.MIN_VALUE;

    private final AtomicLongArray ends = new AtomicLongArray(MITIGATIONS.length);
    private final AtomicIntegerArray startedBy = new AtomicIntegerArray(MITIGATIONS.length);

    private final Allowed allowed;

    private long serverTick = NEVER;
    private volatile long previousServerTick = NEVER; // read by the server's thread

    TimedMitigations(Allowed allowed) {
        this.allowed = allowed;
        for (Mitigation mitigation : MITIGATIONS) {
            end(mitigation);
        }
    }

    public boolean active(Mitigation mitigation, long nanos) {
        return ends.get(mitigation.ordinal()) > nanos && allowed.test(mitigation, nanos);
    }

    boolean expired(Mitigation mitigation, long nanos) {
        return ends.get(mitigation.ordinal()) <= nanos;
    }

    public long remainingNanos(Mitigation mitigation, long nanos) {
        return active(mitigation, nanos) ? ends.get(mitigation.ordinal()) - nanos : 0;
    }

    public int startedBy(Mitigation mitigation) {
        return startedBy.get(mitigation.ordinal());
    }

    @Nullable
    Mitigation active(MitigationType type, long nanos) {
        for (Mitigation mitigation : MITIGATIONS) {
            if (mitigation.type() == type && active(mitigation, nanos)) {
                return mitigation;
            }
        }
        return null;
    }

    void serverTickStart(long nanos) {
        previousServerTick = serverTick;
        serverTick = nanos;
    }

    boolean activeAtServer(MitigationType type, long nanos) {
        return strengthAtServer(type, nanos) < 1.0;
    }

    double strengthAtServer(MitigationType type, long nanos) {
        long received = receivedAfter(nanos);
        double strongest = 1.0;
        for (Mitigation mitigation : MITIGATIONS) {
            if (mitigation.type() == type && active(mitigation, received)) {
                strongest = Math.min(strongest, mitigation.strength());
            }
        }
        return strongest;
    }

    // in a tick the server handles what arrived since the tick before it began
    private long receivedAfter(long nanos) {
        long previous = previousServerTick;
        return previous != NEVER ? Math.min(previous, nanos) : nanos;
    }

    void start(Mitigation mitigation, int check, long nanos) {
        int index = mitigation.ordinal();
        startedBy.set(index, check);
        long end = nanos + TimeUnit.MILLISECONDS.toNanos(mitigation.millis());
        ends.accumulateAndGet(index, end, Math::max);
    }

    void end(Mitigation mitigation) {
        ends.set(mitigation.ordinal(), NEVER);
    }

    @FunctionalInterface
    interface Allowed {

        boolean test(Mitigation mitigation, long nanos);
    }
}
