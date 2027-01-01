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

public record ReplayMitigationText(
        Message enabled,
        Message disabled,
        Message line,
        Message combined,
        Message stopped,
        Message setback,
        Message vehicleSetback,
        Message reason,
        Message blocks,
        Message event) {

    public static final ReplayMitigationText DEFAULT = new ReplayMitigationText(
            ON.line("Replay mitigations enabled"),
            OFF.line("Replay mitigations disabled"),
            LABEL.line("Recorded at <rk_time>: <rk_mitigation>"),
            LABEL.line("Recorded at <rk_time>: <rk_mitigation> <divider>×<rk_times>"),
            Message.of("cancelled <mark><rk_action>"),
            Message.of("<mark>set back"),
            Message.of("<mark>set back the vehicle"),
            Message.of("<label>Reason: <name><rk_reason>"),
            Message.of("<label>Distance: <name><rk_blocks> blocks"),
            Message.of("<label>Event: <name><rk_event>"));
}
