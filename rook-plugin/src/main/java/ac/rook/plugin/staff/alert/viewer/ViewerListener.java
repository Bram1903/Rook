/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.viewer;

import ac.rook.core.alert.AlertKind;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

// called before a staff member's alerts change, by a plugin where one is given. Names the plugin that cancels it
public interface ViewerListener {

    static ViewerListener none() {
        return new ViewerListener() {};
    }

    default Optional<String> switching(UUID viewer, AlertKind kind, boolean on, @Nullable Plugin by) {
        return Optional.empty();
    }

    default Optional<String> focusing(UUID viewer, @Nullable UUID player, @Nullable Plugin by) {
        return Optional.empty();
    }
}
