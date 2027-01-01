/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.debug;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.OFF;

public record DebugText(LagText lag, MonitorText monitor, Message playersOnly) {

    public static final DebugText DEFAULT =
            new DebugText(LagText.DEFAULT, MonitorText.DEFAULT, OFF.line("Specify a player"));
}
