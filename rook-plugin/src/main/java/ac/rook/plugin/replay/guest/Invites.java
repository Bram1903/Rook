/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.guest;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

final class Invites {

    static final Duration OPEN = Duration.ofMinutes(1);
    // longer than it is open, so a late click gets a message
    static final Duration STORED = Duration.ofMinutes(5);

    private final LongSupplier clock;
    private final Map<Invite, Long> sentNanos = new ConcurrentHashMap<>();

    Invites(LongSupplier clock) {
        this.clock = clock;
    }

    boolean open(UUID host, UUID guest) {
        Long sent = sentNanos.get(new Invite(host, guest));
        return sent != null && !older(sent, OPEN);
    }

    // from any host, and also one that is over
    boolean stored(UUID guest) {
        return sentNanos.entrySet().stream()
                .anyMatch(invite -> invite.getKey().guest().equals(guest) && !older(invite.getValue(), STORED));
    }

    void send(UUID host, UUID guest) {
        sentNanos.values().removeIf(sent -> older(sent, STORED));
        sentNanos.put(new Invite(host, guest), clock.getAsLong());
    }

    void end(UUID host, UUID guest) {
        sentNanos.computeIfPresent(new Invite(host, guest), (_, sent) -> ended(sent));
    }

    void end(UUID host) {
        sentNanos.replaceAll((invite, sent) -> invite.host().equals(host) ? ended(sent) : sent);
    }

    private long ended(long sent) {
        return Math.min(sent, clock.getAsLong() - OPEN.toNanos() - 1);
    }

    private boolean older(long sent, Duration age) {
        return clock.getAsLong() - sent > age.toNanos();
    }

    private record Invite(UUID host, UUID guest) {}
}
