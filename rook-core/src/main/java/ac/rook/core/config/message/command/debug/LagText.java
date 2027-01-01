/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.debug;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.ON;

public record LagText(Message added, Message removed, Message current, Message none) {

    public static final LagText DEFAULT = new LagText(
            ON.line("Added <rk_milliseconds> ms of lag to <rk_player> (jitter: <rk_jitter> ms)"),
            ON.line("Removed the added lag from <rk_player>"),
            LABEL.line("<rk_player> has <rk_milliseconds> ms of added lag (jitter: <rk_jitter> ms)"),
            LABEL.line("<rk_player> has no added lag"));
}
