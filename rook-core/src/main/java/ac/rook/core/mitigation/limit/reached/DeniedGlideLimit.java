/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;

// ServerPlayer.stopFallFlying, where only the client has the glider. A click whose correction is still on its way
// may leave it one, so one such glide the server denies is vanilla's, but not the next that a newer click allows
public final class DeniedGlideLimit {

    private static final String DETAILS = "glide";
    private static final int RESPONSE_TICKS = 2; // the server handles a start by the end of its next tick
    private static final int DENIAL_TICKS = 100;
    private static final int NONE = 0;

    private final RookPlayer player;
    private boolean glidesOnServer;
    private boolean again;
    private long started; // the clicks up to the start the server has yet to handle
    private long denied;
    private int ticksToResponse;
    private int denialTicks;

    public DeniedGlideLimit(RookPlayer player) {
        this.player = player;
    }

    public void written(boolean fallFlying) {
        glidesOnServer = fallFlying;
        if (fallFlying) {
            ticksToResponse = 0;
            denied = NONE;
        }
    }

    public void started() {
        if (glidesOnServer) { // Player.tryToStartFallFlying fails in a glide, whatever is worn
            return;
        }
        long clicks = player.trackers().inventory().pendingClicks();
        again |= denied != NONE && clicks > denied;
        if (ticksToResponse == 0) {
            started = clicks;
            ticksToResponse = RESPONSE_TICKS;
        }
    }

    public void serverTickEnd() {
        if (denialTicks > 0 && --denialTicks == 0) {
            denied = NONE;
        }
        if (ticksToResponse == 0 || --ticksToResponse > 0) {
            return;
        }
        if (glidesOnServer) {
            denied = NONE;
        } else if (started != NONE) {
            denied = started;
            denialTicks = DENIAL_TICKS;
        }
    }

    public void tickSimulated(long nanos) {
        if (again && player.recording().mitigates()) {
            player.limits().setBack(new ReachedLimit(Limit.GLIDE_DESYNC, 0, 0, DETAILS), DETAILS, nanos);
        }
        again = false;
    }
}
