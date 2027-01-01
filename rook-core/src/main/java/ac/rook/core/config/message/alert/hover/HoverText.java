/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert.hover;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.AlertLine;

public record HoverText(
        Message description,
        Message types,
        Message detail,
        Message client,
        Message ping,
        Message clicks,
        Message copy) {

    public static final HoverText DEFAULT = new HoverText(
            AlertLine.CHECK.of("<name><rk_description>"),
            AlertLine.CHECK.hover("Types", "<rk_types>"),
            AlertLine.BOTH.hover("Details", "<rk_details>"),
            AlertLine.BOTH.hover("Version", "<rk_client>"),
            AlertLine.BOTH.hover("Ping", "<rk_ping> ms"),
            AlertLine.BOTH.hover("CPS", "<rk_left> left, <rk_right> right"),
            AlertLine.BOTH.of("<body>Click to copy <name><rk_player>"));
}
