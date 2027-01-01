/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record StorageAlertText(Message unreachable, Message full, Message denied, Message working) {

    public static final StorageAlertText DEFAULT = new StorageAlertText(
            OFF.line("Failed to store recordings, retrying: <rk_cause>"),
            OFF.line("The recording storage is full: <rk_cause>"),
            OFF.line("The recording storage denied access: <rk_cause>"),
            ON.line("The recording storage works again"));
}
