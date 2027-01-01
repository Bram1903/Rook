/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.Prefix;
import ac.rook.core.config.message.alert.hover.HoverText;

public record AlertText(
        Message flag,
        Message combined,
        Message flagReason,
        Message combinedReason,
        Message console,
        Message otherServer,
        HoverText hover,
        MitigationAlertText mitigation,
        ConnectionAlertText connection,
        StorageAlertText storage,
        Message update) {

    private static final String FAILED = Prefix.ROOK + "<name><rk_player><body> failed <mark><rk_check><body> ";
    private static final String LEVEL = "VL[<mark><rk_level><body>]";
    private static final String COMBINED = " <divider>×<rk_flags>";
    private static final String REASON = "(<name><rk_reason><body>) ";

    public static final AlertText DEFAULT = new AlertText(
            AlertLine.CHECK.of(FAILED + LEVEL),
            AlertLine.CHECK.of(FAILED + LEVEL + COMBINED),
            AlertLine.CHECK.of(FAILED + REASON + LEVEL),
            AlertLine.CHECK.of(FAILED + REASON + LEVEL + COMBINED),
            AlertLine.BOTH.of("<rk_line>: <rk_details>", "line"),
            AlertLine.BOTH.of("<rk_line> <divider>@ <name><rk_server>", "line"),
            HoverText.DEFAULT,
            MitigationAlertText.DEFAULT,
            ConnectionAlertText.DEFAULT,
            StorageAlertText.DEFAULT,
            Prefix.LABEL.line(
                    "Version <name><rk_version> <label>is available. This server is running <name><rk_installed>"));

    public Message line(boolean reason, boolean combines) {
        if (reason) {
            return combines ? combinedReason : flagReason;
        }
        return combines ? combined : flag;
    }
}
