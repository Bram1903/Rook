/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded.cancel;

import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.running.RequestedMitigation;

import java.util.Arrays;

public record CancelReason(String kind, String by) {

    public static final CancelReason SETBACK = new CancelReason("setback", "");
    public static final CancelReason CLOSED_INVENTORY = new CancelReason("closed", "inventory");

    private static final String MITIGATION = "mitigation";

    private static final CancelReason[] MITIGATIONS = Arrays.stream(Mitigation.values())
            .map(mitigation -> new CancelReason(MITIGATION, mitigation.name()))
            .toArray(CancelReason[]::new);
    private static final CancelReason[] LIMITS = Arrays.stream(Limit.values())
            .map(limit -> new CancelReason("limit", limit.key()))
            .toArray(CancelReason[]::new);

    public static CancelReason of(Mitigation mitigation) {
        return MITIGATIONS[mitigation.ordinal()];
    }

    public static CancelReason of(Limit limit) {
        return LIMITS[limit.ordinal()];
    }

    public static CancelReason of(RequestedMitigation requested) {
        return new CancelReason("plugin", requested.requester().name());
    }

    public boolean byCheck() {
        return kind.equals(MITIGATION);
    }
}
