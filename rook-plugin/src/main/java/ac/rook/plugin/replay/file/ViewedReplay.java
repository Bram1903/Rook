/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.file;

import ac.rook.core.alert.AlertKind;
import ac.rook.core.replay.scene.shared.SharedReplay;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.plugin.staff.alert.viewer.OnlineViewers;
import org.bukkit.permissions.Permissible;

import java.nio.file.Path;

// what one viewer watches. A guest cannot control it
public record ViewedReplay(ShownReplay replay, SharedReplay shared, Path file, String player, boolean hosted) {

    // a guest may not be staff
    public boolean showsFlagsTo(Permissible viewer) {
        return hosted || viewer.hasPermission(OnlineViewers.permission(AlertKind.CHECKS));
    }
}
