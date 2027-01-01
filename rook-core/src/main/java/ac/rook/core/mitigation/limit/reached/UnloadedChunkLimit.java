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
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.position.BlockPosition;

// Bobby, a mod, shows the chunks of an earlier visit until the server sends them
public final class UnloadedChunkLimit {

    private static final int DISTANCE = 2;

    private final RookPlayer player;
    private boolean unloaded;
    private boolean wasUnloaded;
    private boolean settingBack;

    public UnloadedChunkLimit(RookPlayer player) {
        this.player = player;
    }

    public void tickSimulated() {
        Location at = player.simulation().result().tick().previous();
        int x = BlockPosition.floor(at.x());
        int z = BlockPosition.floor(at.z());
        wasUnloaded = unloaded;
        unloaded = player.world().mayNotHaveLoaded(x - DISTANCE, z - DISTANCE, x + DISTANCE, z + DISTANCE);
    }

    public boolean cancels(long nanos) {
        boolean running = player.mitigations().setbacks().running(nanos);
        settingBack &= running;
        if (settingBack) {
            return true;
        }
        if (!unloaded && !wasUnloaded
                || !player.connectionLimits().enabled()
                || player.limits().exempt(Limit.UNLOADED_CHUNK, nanos)) {
            return false;
        }
        settingBack = running
                || player.limits().setBack(new ReachedLimit(Limit.UNLOADED_CHUNK, 0, 0, ""), "moved", nanos)
                        && player.mitigations().setbacks().running(nanos);
        if (settingBack) {
            player.packetCancels().cancelWaiting(MitigationType.MOVE, CancelReason.of(Limit.UNLOADED_CHUNK), nanos);
        }
        return settingBack;
    }
}
