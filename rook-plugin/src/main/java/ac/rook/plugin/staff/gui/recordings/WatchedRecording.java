/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import org.bukkit.entity.Player;

import java.time.Duration;

// starts a replay, on the thread of the viewer
@FunctionalInterface
public interface WatchedRecording {

    void watch(Player viewer, String recording, Duration from);
}
