/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert.hover;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.AlertLine;

public record ConnectionHoverText(Message description, Message notViolation) {

    public static final ConnectionHoverText DEFAULT = new ConnectionHoverText(
            AlertLine.CONNECTION.of("<name><rk_description>"),
            AlertLine.CONNECTION.of("<body>This is not a violation"));
}
