/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.running;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;
import ac.rook.core.request.Requests;

import java.util.List;

final class RunningMitigations {

    private static final Mitigation[] MITIGATIONS = Mitigation.values();

    private final RookPlayer player;
    private final CheckRegistry registry;
    private final MitigationListener listener;
    private final TimedMitigations timed;
    private final Requests<RequestedMitigation> requested;

    private long running;

    RunningMitigations(
            RookPlayer player,
            CheckRegistry registry,
            MitigationListener listener,
            TimedMitigations timed,
            Requests<RequestedMitigation> requested) {
        this.player = player;
        this.registry = registry;
        this.listener = listener;
        this.timed = timed;
        this.requested = requested;
    }

    void started(Mitigation mitigation) {
        running |= bit(mitigation);
    }

    void endOver(boolean mitigates, long nanos) {
        for (long left = running; left != 0; left &= left - 1) {
            Mitigation mitigation = MITIGATIONS[Long.numberOfTrailingZeros(left)];
            if (!mitigates || !timed.active(mitigation, nanos)) {
                end(mitigation, timed.expired(mitigation, nanos) ? Ending.EXPIRED : Ending.TURNED_OFF);
            }
        }
        endExpired(nanos);
    }

    void endExpired(long nanos) {
        List<RequestedMitigation> all = requested.all();
        for (int index = 0; index < all.size(); index++) {
            RequestedMitigation mitigation = all.get(index);
            if (!mitigation.active(nanos)) {
                end(mitigation, Ending.EXPIRED, nanos);
            }
        }
    }

    void end(Mitigation mitigation, Ending end) {
        if ((running & bit(mitigation)) == 0) {
            return;
        }
        running &= ~bit(mitigation);
        if (end != Ending.EXPIRED) { // the server still handles what arrived before
            timed.end(mitigation);
        }
        listener.ended(player, registry.info(timed.startedBy(mitigation)), mitigation, end);
    }

    void end(RequestedMitigation mitigation, Ending end, long nanos) {
        if (!mitigation.ended()) {
            requested.end(mitigation, nanos);
            listener.ended(player, mitigation, end);
        }
    }

    void quit(long nanos) {
        for (long left = running; left != 0; left &= left - 1) {
            end(MITIGATIONS[Long.numberOfTrailingZeros(left)], Ending.QUIT);
        }
        for (RequestedMitigation mitigation : requested.all()) {
            end(mitigation, Ending.QUIT, nanos);
        }
    }

    private static long bit(Mitigation mitigation) {
        return 1L << mitigation.ordinal();
    }
}
