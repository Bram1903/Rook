/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.setback;

import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.result.UncheckedReason;

// ServerPlayer.setCamera teleports the player ahead of each camera, since the client moved on unseen. Where a plugin
// sends the camera back alone, it waits for a teleport of the server
public final class CameraReturn {

    private static final long NEVER = Long.MIN_VALUE;

    private final RookPlayer player;
    private final MitigationActions actions;
    private long teleportedAt = NEVER;
    private long heldAt = NEVER;
    private boolean away;
    private boolean replaced;

    public CameraReturn(RookPlayer player, MitigationActions actions) {
        this.player = player;
        this.actions = actions;
    }

    public void teleported(long nanos) {
        teleportedAt = nanos;
    }

    public void newPlayer() {
        away = false;
        heldAt = NEVER;
        replaced = false;
    }

    public void otherCamera() {
        away = true;
        replaced = heldAt != NEVER;
    }

    public boolean holds(long nanos) {
        long tick = player.serverTicks().started();
        boolean waited = heldAt != NEVER && heldAt < tick;
        if (!away || waited || teleportedAt >= tick || !player.recording().mitigates()) {
            boolean cancels = replaced;
            away = replaced;
            heldAt = NEVER;
            replaced = false;
            return cancels;
        }
        if (heldAt == NEVER) {
            heldAt = nanos;
            actions.returnCamera(player.user());
        }
        replaced = false;
        return true;
    }

    // the player stays where the server has it
    public void tickSimulated(long nanos) {
        SimulationResult result = player.simulation().result();
        SetbackProcessor setbacks = player.mitigations().setbacks();
        if (result.uncheckedReason() == UncheckedReason.CAMERA_AWAY
                && !setbacks.inVehicle()
                && player.recording().mitigates()) {
            setbacks.tryStart(nanos);
            player.packetCancels().cancelWaiting(MitigationType.MOVE, CancelReason.SETBACK, nanos);
        }
    }
}
