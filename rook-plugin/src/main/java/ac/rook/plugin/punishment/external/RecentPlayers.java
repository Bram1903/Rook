/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class RecentPlayers {

    private final Map<UUID, Long> addedNanos = new ConcurrentHashMap<>();
    private final long spanNanos;
    private final LongSupplier clock;

    public RecentPlayers(Duration span, LongSupplier clock) {
        this.spanNanos = span.toNanos();
        this.clock = clock;
    }

    public void add(UUID player) {
        long nanos = clock.getAsLong();
        addedNanos.values().removeIf(previous -> nanos - previous > spanNanos);
        addedNanos.put(player, nanos);
    }

    public boolean has(UUID player) {
        Long nanos = addedNanos.get(player);
        return nanos != null && clock.getAsLong() - nanos <= spanNanos;
    }
}
