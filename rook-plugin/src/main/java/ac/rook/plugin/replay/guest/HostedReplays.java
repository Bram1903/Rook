/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.guest;

import ac.rook.plugin.replay.file.OpenedReplay;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

// the running replays by their host, and which of them each guest watches
public final class HostedReplays {

    private final Map<UUID, OpenedReplay.Ready> byHost = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> hostByGuest = new ConcurrentHashMap<>();

    @Getter(AccessLevel.PACKAGE)
    private final Invites invites;

    public HostedReplays(LongSupplier clock) {
        this.invites = new Invites(clock);
    }

    public Optional<OpenedReplay.Ready> of(UUID host) {
        return Optional.ofNullable(byHost.get(host));
    }

    public void start(UUID host, OpenedReplay.Ready replay) {
        byHost.put(host, replay);
    }

    // they may have opened another by now
    public void end(UUID host, OpenedReplay.Ready replay) {
        if (byHost.remove(host, replay)) {
            invites.end(host);
        }
    }

    boolean watches(UUID guest, UUID host) {
        return host.equals(hostByGuest.get(guest));
    }

    void join(UUID guest, UUID host) {
        hostByGuest.put(guest, host);
    }

    void leave(UUID guest) {
        hostByGuest.remove(guest);
    }
}
