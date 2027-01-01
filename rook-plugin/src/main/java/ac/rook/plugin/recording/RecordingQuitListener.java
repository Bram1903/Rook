/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording;

import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.plugin.runtime.PacketClock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class RecordingQuitListener implements Listener {

    private final WaitingRecordings waiting;

    public RecordingQuitListener(WaitingRecordings waiting) {
        this.waiting = waiting;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerKick(PlayerKickEvent event) {
        if (!leavesThemselves(event.getCause())) {
            waiting.cancelShadow(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        waiting.left(event.getPlayer().getUniqueId(), PacketClock.nanos());
    }

    private static boolean leavesThemselves(PlayerKickEvent.Cause cause) {
        return cause == PlayerKickEvent.Cause.TIMEOUT || cause == PlayerKickEvent.Cause.IDLING;
    }
}
