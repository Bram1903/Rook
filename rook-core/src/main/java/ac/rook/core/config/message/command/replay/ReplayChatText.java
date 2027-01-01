/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.replay;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record ReplayChatText(Message enabled, Message disabled, Message typed, Message sent, Message shown) {

    public static final ReplayChatText DEFAULT = new ReplayChatText(
            ON.line("Replay chat enabled"),
            OFF.line("Replay chat disabled"),
            LABEL.line("Recorded at <rk_time>: <name><rk_sender> <label>typed: <body><rk_message>"),
            LABEL.line("Recorded at <rk_time>: <name><rk_sender><label>: <body><rk_message>"),
            LABEL.line("Recorded at <rk_time>: <body><rk_message>"));
}
