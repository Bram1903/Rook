/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.staff.command.CommandCall;

import java.util.Optional;

final class AlertChange {

    private AlertChange() {}

    // ends the command where a plugin cancelled the change
    static void require(Optional<String> cancelledBy, CommandCall call, ConfigHolder config) {
        if (cancelledBy.isPresent()) {
            call.fail(config.current().messages().command().alerts().stopped(), "plugin", cancelledBy.get());
        }
    }
}
