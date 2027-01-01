/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.Prefix;
import ac.rook.core.config.message.alert.hover.MitigationHoverText;

public record MitigationAlertText(Message mitigation, Message combined, MitigationHoverText hover) {

    private static final String MITIGATION =
            Prefix.ROOK + "<name><rk_player> <mark><rk_mitigation> <body>[<name><rk_check><body>]";

    public static final MitigationAlertText DEFAULT = new MitigationAlertText(
            AlertLine.MITIGATION.of(MITIGATION),
            AlertLine.MITIGATION.of(MITIGATION + " <divider>×<rk_count>"),
            MitigationHoverText.DEFAULT);

    public Message line(boolean combines) {
        return combines ? combined : mitigation;
    }
}
