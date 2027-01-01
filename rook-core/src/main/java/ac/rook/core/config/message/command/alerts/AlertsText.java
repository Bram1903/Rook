/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.alerts;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record AlertsText(Message enabled, Message disabled, Message focus, Message stopped) {

    public static final AlertsText DEFAULT = new AlertsText(
            ON.line("Alerts enabled"),
            OFF.line("Alerts disabled"),
            ON.line("Only showing alerts for <rk_player>"),
            OFF.line("Failed to change your alerts: cancelled by <rk_plugin>"));
}
