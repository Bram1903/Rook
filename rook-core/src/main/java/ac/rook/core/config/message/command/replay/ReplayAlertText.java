/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.replay;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;

public record ReplayAlertText(
        Message flag,
        Message combined,
        Message punishment,
        Message entry,
        Message data,
        Message reason,
        Message mitigations,
        Message seek) {

    public static final ReplayAlertText DEFAULT = new ReplayAlertText(
            LABEL.line("Recorded at <rk_time>: <mark><rk_check><body> VL[<mark><rk_level><body>]"),
            LABEL.line("Recorded at <rk_time>: <mark><rk_check><body> VL[<mark><rk_level><body>] <divider>×<rk_flags>"),
            LABEL.line("Recorded at <rk_time>: <off><rk_punishment><label> <rk_run>"),
            LABEL.line("Recorded at <rk_time>: <mark><rk_source> <rk_name> <body><rk_details>"),
            Message.of("<label><rk_key>: <name><rk_value>"),
            Message.of("<label>Reason: <name><rk_reason>"),
            Message.of("<label>Mitigations: <name><rk_mitigations>"),
            Message.of("<body>Click to jump to this moment"));
}
