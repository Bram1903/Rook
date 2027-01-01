/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.request;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.PluginRequest;
import ac.rook.protocol.RookProtocol;

import java.time.Duration;
import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.function.ObjLongConsumer;

public record PlayerAccess(RookPlayer player, RookProtocol rookProtocol, LongSupplier clock) {

    public void change(ObjLongConsumer<RookPlayer> change) {
        rookProtocol.execute(player.user(), () -> change.accept(player, clock.getAsLong()));
    }

    public long nanos() {
        return clock.getAsLong();
    }

    public boolean active(PluginRequest request) {
        return !player.disconnected() && request.active(nanos());
    }

    public Optional<Duration> remaining(PluginRequest request) {
        if (!active(request)) {
            return Optional.of(Duration.ZERO);
        }
        long nanos = request.remainingNanos(nanos());
        return nanos == PluginRequest.UNTIL_ENDED ? Optional.empty() : Optional.of(Duration.ofNanos(nanos));
    }
}
