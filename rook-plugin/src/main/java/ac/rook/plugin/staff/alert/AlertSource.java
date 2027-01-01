/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.violation.Violation;
import org.bukkit.plugin.Plugin;

// what the event of an alert has beside the alert
sealed interface AlertSource {

    record Check(RookUser user, Violation violation) implements AlertSource {}

    record External(RookUser user, Plugin plugin, RookPluginAlert alert) implements AlertSource {}

    record Applied(RookUser user) implements AlertSource {}
}
