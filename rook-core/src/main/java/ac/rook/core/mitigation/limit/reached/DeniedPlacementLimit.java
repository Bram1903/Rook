/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.tick.position.ClientPlacements;

// for a moment only the client has a block Rook cancelled, from which it could climb. One the server denies is
// vanilla's, until the client climbs from it to the next
public final class DeniedPlacementLimit {

    private static final String DETAILS = "cancelled";

    private final RookPlayer player;

    public DeniedPlacementLimit(RookPlayer player) {
        this.player = player;
    }

    public void tickSimulated(long nanos) {
        ClientPlacements placements = player.simulation().result().tick().placements();
        boolean climbs = placements.climbed() && player.simulation().config().preventGhostClimbing();
        if ((climbs || placements.setsBack()) && player.recording().mitigates()) {
            ReachedLimit limit = new ReachedLimit(Limit.GHOST_BLOCK, 0, 0, DETAILS);
            player.limits().setBack(limit, DETAILS, nanos);
            if (placements.setsBack() && player.mitigations().setbacks().running(nanos)) {
                player.packetCancels().cancelWaiting(MitigationType.MOVE, CancelReason.of(limit.limit()), nanos);
            }
        }
    }
}
