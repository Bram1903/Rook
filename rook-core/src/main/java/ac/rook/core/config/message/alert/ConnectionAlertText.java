/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.Prefix;
import ac.rook.core.config.message.alert.hover.ConnectionHoverText;

public record ConnectionAlertText(Message limit, Message combined, ConnectionHoverText hover) {

    private static final String LIMIT =
            Prefix.ROOK + "<name><rk_player> <mark><rk_limit> <body>[<name><rk_action><body>]";

    public static final ConnectionAlertText DEFAULT = new ConnectionAlertText(
            AlertLine.CONNECTION.of(LIMIT),
            AlertLine.CONNECTION.of(LIMIT + " <divider>×<rk_count>"),
            ConnectionHoverText.DEFAULT);

    public Message line(boolean combines) {
        return combines ? combined : limit;
    }
}
