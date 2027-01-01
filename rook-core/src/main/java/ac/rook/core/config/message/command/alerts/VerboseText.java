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

public record VerboseText(Message enabled, Message disabled) {

    public static final VerboseText DEFAULT = new VerboseText(ON.line("Verbose enabled"), OFF.line("Verbose disabled"));
}
