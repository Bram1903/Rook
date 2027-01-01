/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.alerts;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record MitigationsText(Message enabled, Message disabled, Message active, Message none) {

    public static final MitigationsText DEFAULT = new MitigationsText(
            ON.line("Mitigation alerts enabled"),
            OFF.line("Mitigation alerts disabled"),
            LABEL.line("<rk_mitigation> for <name><rk_left> <label>(<name><rk_source><label>)"),
            LABEL.line("<rk_player> has no active mitigations"));
}
