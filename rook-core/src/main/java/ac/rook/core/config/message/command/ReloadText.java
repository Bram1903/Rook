/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record ReloadText(
        Message done, Message unchanged, Message changed, Message changedSecret, Message more, Message failed) {

    public static final ReloadText DEFAULT = new ReloadText(
            ON.line("Reloaded the configuration"),
            ON.line("Reloaded the configuration, nothing changed"),
            Message.of("<name><rk_key><label>: <rk_before> → <rk_after>"),
            Message.of("<name><rk_key><label>: changed"),
            Message.of("<label>and <rk_count> more"),
            OFF.line("Failed to reload: <rk_cause>"));
}
